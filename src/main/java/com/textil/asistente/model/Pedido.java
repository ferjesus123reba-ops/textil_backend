package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedido")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Pedido {
    public static final String PATRON_CODIGO = "PED-\\d{4}-\\d{4}";

    @Id
    @Column(length = 15)
    private String codigo;

    /** Dato comercial: oculto para Operario (RNF02). */
    @Column(nullable = false, length = 80)
    private String cliente;

    @Column(nullable = false, length = 120)
    private String producto;

    @Column(nullable = false)
    private Integer cantidad;

    /** Dato comercial: oculto para Operario (RNF02). */
    @Column(name = "monto_usd", precision = 12, scale = 2)
    private BigDecimal montoUsd;

    @Column(name = "fecha_entrega", nullable = false)
    private LocalDate fechaEntrega;

    /** PENDIENTE, EN_PROCESO, RETRASADO, TERMINADO */
    @Column(nullable = false, length = 20)
    private String estado;

    @Column(name = "etapa_actual", nullable = false, length = 30)
    private String etapaActual;

    @Column(nullable = false, length = 80)
    private String ubicacion;

    @Column(name = "avance_pct", nullable = false)
    private Integer avancePct;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "fuente_id")
    private Fuente fuente;

    @Builder.Default
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("orden ASC")
    private List<EtapaPedido> etapas = new ArrayList<>();
}
