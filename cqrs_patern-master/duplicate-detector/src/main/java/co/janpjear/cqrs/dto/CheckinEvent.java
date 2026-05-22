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
public class CheckinEvent {
    private String boletaId;
    private String nombre;
    private String cedula;
    private String correo;
    private String telefono;
    private String ciudad;
    private Short puerta;
    private String tipo;
    private LocalDateTime ingresadoEn;
}
