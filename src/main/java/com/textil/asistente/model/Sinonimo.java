package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

/** Vocabulario del rubro: "tenido" se entiende como "tintoreria", etc. */
@Entity
@Table(name = "sinonimo")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Sinonimo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String termino;

    @Column(nullable = false, length = 40)
    private String equivalente;

    public Sinonimo(String termino, String equivalente) {
        this.termino = termino;
        this.equivalente = equivalente;
    }
}
