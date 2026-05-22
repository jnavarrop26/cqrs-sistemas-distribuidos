package co.janpjear.cqrs.controller;

import co.janpjear.cqrs.dto.CheckinRequestDTO;
import co.janpjear.cqrs.dto.CheckinResponseDTO;
import co.janpjear.cqrs.service.CheckinService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/checkins")
@AllArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class CheckinRestController {

    private final CheckinService checkinService;

    @PostMapping
    public ResponseEntity<CheckinResponseDTO> registrar(@RequestBody CheckinRequestDTO request) {
        log.info("Recibida solicitud de checkin para: {}", request.getNombre());

        CheckinResponseDTO response = checkinService.registrar(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
