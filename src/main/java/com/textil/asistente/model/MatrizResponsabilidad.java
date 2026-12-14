package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "matriz_responsabilidad")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MatrizResponsabilidad {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tipo_incidencia", nullable = false, length = 100)
    private String tipoIncidencia;

    @Column(nullable = false, length = 40)
    private String proceso;

    @Column(name = "palabras_clave", nullable = false, length = 500)
    private String palabrasClave;

    /** BAJA, MEDIA, ALTA */
    @Column(nullable = false, length = 10)
    private String criticidad;

    @Column(name = "rol_responsable", nullable = false, length = 80)
    private String rolResponsable;

    @Column(name = "rol_escalamiento", nullable = false, length = 80)
    private String rolEscalamiento;

    @Column(nullable = false, length = 80)
    private String contacto;

    @Column(name = "accion_inmediata", nullable = false, length = 300)
    private String accionInmediata;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "fuente_id")
    private Fuente fuente;
}
