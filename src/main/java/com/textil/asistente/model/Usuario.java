package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuario")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 60)
    private String nombres;

    @Column(nullable = false, length = 60)
    private String apellidos;

    /** Apodo unico: se usara para las menciones con @ (ampliacion). */
    @Column(unique = true, length = 30)
    private String apodo;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(length = 9)
    private String celular;

    /** Siempre BCrypt. Nunca se envia al frontend. */
    @Column(nullable = false)
    private String password;

    /** Proceso o area: Tejeduria, Tintoreria, Corte, Costura, Acabados, Empaque, Planeamiento, Gerencia. */
    @Column(length = 40)
    private String area;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "rol_id")
    private Rol rol;

    @Builder.Default
    @Column(nullable = false)
    private Boolean activo = true;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @PrePersist
    void alCrear() {
        creadoEn = LocalDateTime.now();
    }

    public String getNombreCompleto() {
        return nombres + " " + apellidos;
    }
}
