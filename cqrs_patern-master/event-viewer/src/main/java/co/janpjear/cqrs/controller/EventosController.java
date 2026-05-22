package co.janpjear.cqrs.controller;

import co.janpjear.cqrs.persistence.entity.CheckinEvent;
import co.janpjear.cqrs.service.EventViewerService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@AllArgsConstructor
@Slf4j
public class EventosController {

    private final EventViewerService eventViewerService;

    @GetMapping("/eventos")
    public String listarEventos(
            @RequestParam(required = false) String ciudad,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) Short puerta,
            Model model
    ) {
        log.info("Mostrando vista de eventos - ciudad={}, tipo={}, puerta={}",
                 ciudad, tipo, puerta);

        List<CheckinEvent> eventos;

        if (ciudad != null && !ciudad.isEmpty()) {
            eventos = eventViewerService.obtenerPorCiudad(ciudad);
            model.addAttribute("filtro", "Ciudad: " + ciudad);
        } else if (tipo != null && !tipo.isEmpty()) {
            eventos = eventViewerService.obtenerPorTipo(tipo);
            model.addAttribute("filtro", "Tipo: " + tipo);
        } else if (puerta != null) {
            eventos = eventViewerService.obtenerPorPuerta(puerta);
            model.addAttribute("filtro", "Puerta: " + puerta);
        } else {
            eventos = eventViewerService.obtenerTodos();
        }

        model.addAttribute("eventos", eventos);
        model.addAttribute("total", eventos.size());

        return "eventos";
    }
}
