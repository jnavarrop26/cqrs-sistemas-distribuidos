package co.janpjear.cqrs.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FraudAlert {
    private String boletaId;
    private String cedula;
    private String nombre;
    private String motivo;
    private LocalDateTime timestamp;
}
