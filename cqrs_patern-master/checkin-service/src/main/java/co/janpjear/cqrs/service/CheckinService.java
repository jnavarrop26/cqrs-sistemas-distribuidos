package co.janpjear.cqrs.service;

import co.janpjear.cqrs.dto.CheckinEvent;
import co.janpjear.cqrs.dto.CheckinRequestDTO;
import co.janpjear.cqrs.dto.CheckinResponseDTO;
import co.janpjear.cqrs.persistence.entity.Checkin;
import co.janpjear.cqrs.persistence.repository.CheckinRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
public class CheckinService {

    private final CheckinRepository checkinRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional
    public CheckinResponseDTO registrar(CheckinRequestDTO request) {
        // 1. Generar UUID para boleta_id
        UUID boletaId = UUID.randomUUID();
        log.info("Generando boleta con ID: {}", boletaId);

        // 2. Crear entidad Checkin
        Checkin checkin = Checkin.builder()
                .boletaId(boletaId.toString())
                .nombre(request.getNombre())
                .cedula(request.getCedula())
                .correo(request.getCorreo())
                .telefono(request.getTelefono())
                .ciudad(request.getCiudad())
                .puerta(request.getPuerta())
                .tipo(request.getTipo())
                .ingresadoEn(LocalDateTime.now())
                .build();

        // 3. Persist in PostgreSQL
        Checkin savedCheckin = checkinRepository.save(checkin);
        log.info("Checkin persistido en PostgreSQL: {}", savedCheckin.getBoletaId());

        // 4. Crear evento para Kafka
        CheckinEvent event = CheckinEvent.builder()
                .boletaId(savedCheckin.getBoletaId())
                .nombre(savedCheckin.getNombre())
                .cedula(savedCheckin.getCedula())
                .correo(savedCheckin.getCorreo())
                .telefono(savedCheckin.getTelefono())
                .ciudad(savedCheckin.getCiudad())
                .puerta(savedCheckin.getPuerta())
                .tipo(savedCheckin.getTipo())
                .ingresadoEn(savedCheckin.getIngresadoEn())
                .build();

        // 5. Publicar evento en Kafka
        kafkaTemplate.send("checkin.events", event);
        log.info("Evento publicado en Kafka topic 'checkin.events': {}", event.getBoletaId());

        // 6. Retornar respuesta
        return new CheckinResponseDTO(
                savedCheckin.getBoletaId(),
                savedCheckin.getIngresadoEn()
        );
    }
}
