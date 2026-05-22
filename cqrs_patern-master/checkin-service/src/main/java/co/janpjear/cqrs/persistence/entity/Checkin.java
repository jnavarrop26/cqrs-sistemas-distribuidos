package co.janpjear.cqrs.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "checkins")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Checkin {
    @Id
    @Column(name = "boleta_id", length = 36)
    private String boletaId;

    @Column(name = "nombre", length = 100, nullable = false)
    private String nombre;

    @Column(name = "cedula", length = 12, nullable = false)
    private String cedula;

    @Column(name = "correo", length = 100, nullable = false)
    private String correo;

    @Column(name = "telefono", length = 10, nullable = false)
    private String telefono;

    @Column(name = "ciudad", length = 50, nullable = false)
    private String ciudad;

    @Column(name = "puerta", nullable = false)
    private Short puerta;

    @Column(name = "tipo", length = 20, nullable = false)
    private String tipo;

    @Column(name = "ingresado_en")
    private LocalDateTime ingresadoEn;

    @PrePersist
    protected void onCreate() {
        if (ingresadoEn == null) {
            ingresadoEn = LocalDateTime.now();
        }
    }
}
