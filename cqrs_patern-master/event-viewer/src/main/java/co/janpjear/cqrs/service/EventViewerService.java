package co.janpjear.cqrs.service;

import co.janpjear.cqrs.persistence.entity.CheckinEvent;
import co.janpjear.cqrs.persistence.repository.CheckinEventRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
@Slf4j
public class EventViewerService {

    private final CheckinEventRepository checkinEventRepository;

    /**
     * Kafka listener que consume eventos del tópico checkin.events
     */
    @KafkaListener(topics = "checkin.events", groupId = "checkin-event-group")
    public void processCheckinEvent(CheckinEvent event) {
        log.info("Evento recibido de Kafka: boleta_id={}, nombre={}",
                 event.getBoletaId(), event.getNombre());

        try {
            // Guardar o actualizar el evento en MongoDB
            checkinEventRepository.save(event);
            log.info("Evento persistido en MongoDB: {}", event.getBoletaId());

        } catch (Exception e) {
            log.error("Error al persistir evento en MongoDB: {}", e.getMessage(), e);
        }
    }

    /**
     * Obtener todos los eventos registrados
     */
    public List<CheckinEvent> obtenerTodos() {
        return checkinEventRepository.findAll();
    }

    /**
     * Filtrar eventos por ciudad
     */
    public List<CheckinEvent> obtenerPorCiudad(String ciudad) {
        return checkinEventRepository.findByCiudad(ciudad);
    }

    /**
     * Filtrar eventos por tipo de boleta
     */
    public List<CheckinEvent> obtenerPorTipo(String tipo) {
        return checkinEventRepository.findByTipo(tipo);
    }

    /**
     * Filtrar eventos por puerta
     */
    public List<CheckinEvent> obtenerPorPuerta(Short puerta) {
        return checkinEventRepository.findByPuerta(puerta);
    }
}
