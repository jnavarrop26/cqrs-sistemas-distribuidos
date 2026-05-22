package co.janpjear.cqrs.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "checkin_events")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CheckinEvent {

    @Id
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
