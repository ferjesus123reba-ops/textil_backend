package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Mensaje entre usuarios. Un mensaje raiz abre un hilo y nombra a los involucrados con @apodo;
 * solo el autor y los mencionados ven y responden el hilo.
 */
@Entity
@Table(name = "mensaje")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Mensaje {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @Column(nullable = false, length = 500)
    private String texto;

    /** null = mensaje raiz del hilo. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hilo_id")
    private Mensaje hilo;

    @Builder.Default
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "mensaje_mencion", joinColumns = @JoinColumn(name = "mensaje_id"),
            inverseJoinColumns = @JoinColumn(name = "usuario_id"))
    private Set<Usuario> mencionados = new LinkedHashSet<>();

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @PrePersist
    void alCrear() {
        if (creadoEn == null) creadoEn = LocalDateTime.now();
    }
}
