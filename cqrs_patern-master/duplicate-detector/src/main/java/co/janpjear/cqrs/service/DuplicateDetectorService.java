package co.janpjear.cqrs.service;

import co.janpjear.cqrs.dto.CheckinEvent;
import co.janpjear.cqrs.dto.FraudAlert;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class DuplicateDetectorService {

    private final RedisTemplate<String, String> redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${fraud-detection.cedula-ttl:14400}")
    private long cedulaTtl;

    public DuplicateDetectorService(RedisTemplate<String, String> redisTemplate,
                                    KafkaTemplate<String, Object> kafkaTemplate) {
        this.redisTemplate = redisTemplate;
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Kafka listener que consume eventos del tópico checkin.events
     * y detecta intentos de ingreso duplicado por cédula
     */
    @KafkaListener(topics = "checkin.events", groupId = "duplicate-detector-group")
    public void processCheckinEvent(CheckinEvent event) {
        log.info("Evento recibido para detección: boleta_id={}, cedula={}",
                 event.getBoletaId(), event.getCedula());

        String redisKey = "cedula:" + event.getCedula();

        try {
            // Intentar establecer la llave en Redis con SETNX (SET if Not eXists)
            Boolean isFirstTime = redisTemplate.opsForValue()
                    .setIfAbsent(redisKey, "1", cedulaTtl, TimeUnit.SECONDS);

            if (Boolean.TRUE.equals(isFirstTime)) {
                // Primera vez que se ve esta cédula - ingreso válido
                log.info("Ingreso válido - Primera vez para cédula: {}", event.getCedula());

            } else {
                // Cédula ya existe en Redis - intento de reingreso detectado
                log.warn("⚠️  FRAUDE DETECTADO - Intento de reingreso con cédula: {}", event.getCedula());

                // Crear alerta de fraude
                FraudAlert alert = FraudAlert.builder()
                        .boletaId(event.getBoletaId())
                        .cedula(event.getCedula())
                        .nombre(event.getNombre())
                        .motivo("ingreso duplicado")
                        .timestamp(LocalDateTime.now())
                        .build();

                // Publicar alerta en tópico fraud.alerts
                kafkaTemplate.send("fraud.alerts", alert);
                log.info("Alerta de fraude publicada en tópico 'fraud.alerts' para boleta: {}",
                         event.getBoletaId());
            }

        } catch (Exception e) {
            log.error("Error al procesar evento de checkin: {}", e.getMessage(), e);
        }
    }
}
