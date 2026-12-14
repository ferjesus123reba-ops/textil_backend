package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Caso que el asistente no resuelve y pasa a una persona (RF05, RN03). */
@Entity
@Table(name = "derivacion")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Derivacion {
    public static final String PENDIENTE = "PENDIENTE";
    public static final String ATENDIDA = "ATENDIDA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "consulta_id", unique = true)
    private Consulta consulta;

    @Column(name = "rol_destino", nullable = false, length = 80)
    private String rolDestino;

    @Column(nullable = false, length = 300)
    private String motivo;

    @Column(nullable = false)
    private Boolean critica;

    @Column(nullable = false, length = 20)
    private String estado;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "atendido_por")
    private Usuario atendidoPor;

    @Column(length = 500)
    private String comentario;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "atendido_en")
    private LocalDateTime atendidoEn;

    /** El solicitante ya vio la respuesta del responsable (aviso en su chat y menu). */
    @Column(name = "visto_solicitante")
    private Boolean vistoSolicitante;

    /** El responsable autorizo que su respuesta quede como conocimiento citable por el asistente (RF04). */
    @Column(name = "compartida")
    private Boolean compartida;

    @PrePersist
    void alCrear() {
        if (creadoEn == null) creadoEn = LocalDateTime.now();
    }
}
