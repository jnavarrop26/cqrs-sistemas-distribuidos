package co.janpjear.cqrs.controller;

import co.janpjear.cqrs.persistence.entity.CheckinEvent;
import co.janpjear.cqrs.service.EventViewerService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/events")
@AllArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class EventRestController {

    private final EventViewerService eventViewerService;

    @GetMapping
    public ResponseEntity<List<CheckinEvent>> obtenerEventos(
            @RequestParam(required = false) String ciudad,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) Short puerta
    ) {
        log.info("Recibida solicitud GET /events - ciudad={}, tipo={}, puerta={}",
                 ciudad, tipo, puerta);

        List<CheckinEvent> eventos;

        if (ciudad != null) {
            eventos = eventViewerService.obtenerPorCiudad(ciudad);
        } else if (tipo != null) {
            eventos = eventViewerService.obtenerPorTipo(tipo);
        } else if (puerta != null) {
            eventos = eventViewerService.obtenerPorPuerta(puerta);
        } else {
            eventos = eventViewerService.obtenerTodos();
        }

        log.info("Retornando {} eventos", eventos.size());
        return ResponseEntity.ok(eventos);
    }
}
