package co.janpjear.cqrs.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CheckinRequestDTO {
    private String nombre;
    private String cedula;
    private String correo;
    private String telefono;
    private String ciudad;
    private Short puerta;
    private String tipo;
}
