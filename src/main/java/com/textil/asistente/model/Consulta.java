package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Registro de cada pregunta hecha al asistente (trazabilidad RN01). */
@Entity
@Table(name = "consulta")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Consulta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, length = 500)
    private String texto;

    /** PROCEDIMIENTO, PEDIDO, INCIDENCIA, CRITICA, SALUDO, ACLARACION */
    @Column(nullable = false, length = 20)
    private String intencion;

    /** RESPONDIDA, SIN_RESPUESTA, DERIVADA, CRITICA, ACLARACION */
    @Column(nullable = false, length = 20)
    private String resultado;

    @Column(name = "registro_tipo", length = 20)
    private String registroTipo;

    @Column(name = "registro_id", length = 30)
    private String registroId;

    private Double puntaje;

    @Column(name = "fuente_texto", length = 200)
    private String fuenteTexto;

    /** Feedback de la persona: 1 = util, -1 = no util, null = sin valorar. */
    private Integer valoracion;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @PrePersist
    void alCrear() {
        if (creadoEn == null) creadoEn = LocalDateTime.now();
    }
}
