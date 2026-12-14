package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "adjunto")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Adjunto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "burbuja_id")
    private Burbuja burbuja;

    @Column(nullable = false, length = 150)
    private String nombre;

    /** IMAGEN o VIDEO */
    @Column(nullable = false, length = 10)
    private String tipo;

    @Column(name = "content_type", nullable = false, length = 60)
    private String contentType;

    /** Nombre del archivo en la carpeta de subidas, o public_id si esta en Cloudinary. */
    @Column(nullable = false, length = 120)
    private String archivo;

    /** URL publica (https) cuando el archivo esta en Cloudinary; null si esta en disco local. */
    @Column(length = 300)
    private String url;

    @Column(nullable = false)
    private Long tamano;
}
