package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Burbuja del tablero; al abrirla muestra su tarjeta (nombre, descripcion, etiquetas, fechas, adjuntos). */
@Entity
@Table(name = "burbuja")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Burbuja {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @Column(nullable = false, length = 80)
    private String titulo;

    @Column(length = 1000)
    private String descripcion;

    /** Color de la burbuja en formato #RRGGBB. */
    @Column(nullable = false, length = 7)
    private String color;

    @Column(name = "pos_x", nullable = false)
    private Integer posX;

    @Column(name = "pos_y", nullable = false)
    private Integer posY;

    @Column(name = "fecha_entrega")
    private LocalDate fechaEntrega;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    /** Sube en cada edicion: el asistente la cita como version (RF04). */
    @Builder.Default
    @Column(nullable = false)
    private Integer version = 1;

    @Builder.Default
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "burbuja_etiqueta", joinColumns = @JoinColumn(name = "burbuja_id"))
    @Column(name = "etiqueta", length = 30)
    private Set<String> etiquetas = new LinkedHashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "burbuja", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<Adjunto> adjuntos = new ArrayList<>();

    @PrePersist
    void alCrear() {
        creadoEn = LocalDateTime.now();
        actualizadoEn = creadoEn;
    }
}
