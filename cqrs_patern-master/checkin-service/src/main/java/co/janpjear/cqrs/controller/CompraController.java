package co.janpjear.cqrs.controller;

import co.janpjear.cqrs.dto.CheckinRequestDTO;
import co.janpjear.cqrs.dto.CheckinResponseDTO;
import co.janpjear.cqrs.service.CheckinService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@AllArgsConstructor
@Slf4j
public class CompraController {

    private final CheckinService checkinService;

    @GetMapping("/compra")
    public String mostrarFormulario(Model model) {
        model.addAttribute("checkinForm", new CheckinRequestDTO());
        return "compra";
    }

    @PostMapping("/compra/registrar")
    public String registrarCompra(@ModelAttribute CheckinRequestDTO form, Model model) {
        log.info("Procesando formulario de compra para: {}", form.getNombre());

        try {
            CheckinResponseDTO respuesta = checkinService.registrar(form);

            model.addAttribute("boletaId", respuesta.getBoletaId());
            model.addAttribute("nombre", form.getNombre());
            model.addAttribute("ingresadoEn", respuesta.getIngresadoEn());
            model.addAttribute("success", true);

        } catch (Exception e) {
            log.error("Error al procesar compra: {}", e.getMessage());
            model.addAttribute("error", "Error al procesar la compra: " + e.getMessage());
        }

        model.addAttribute("checkinForm", new CheckinRequestDTO());
        return "compra";
    }
}
