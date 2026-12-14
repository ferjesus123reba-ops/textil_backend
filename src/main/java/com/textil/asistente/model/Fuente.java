package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/** Documento o sistema de donde sale la informacion (RF04, RN01). */
@Entity
@Table(name = "fuente")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Fuente {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    /** INSTRUCTIVO, SISTEMA, MATRIZ */
    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false, length = 20)
    private String version;

    @Column(name = "fecha_vigencia", nullable = false)
    private LocalDate fechaVigencia;
}
