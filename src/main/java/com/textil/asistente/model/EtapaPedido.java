package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "etapa_pedido")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EtapaPedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_codigo")
    private Pedido pedido;

    @Column(nullable = false, length = 30)
    private String etapa;

    @Column(nullable = false)
    private Integer orden;

    /** COMPLETADA, EN_CURSO, PENDIENTE */
    @Column(nullable = false, length = 20)
    private String estado;

    @Column(name = "avance_pct", nullable = false)
    private Integer avancePct;

    private LocalDate inicio;
    private LocalDate fin;
}
