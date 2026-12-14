package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "procedimiento")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Procedimiento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 40)
    private String proceso;

    @Column(nullable = false, length = 1000)
    private String resumen;

    /** Pasos separados por salto de linea. */
    @Column(nullable = false, length = 3000)
    private String pasos;

    @Column(name = "palabras_clave", nullable = false, length = 500)
    private String palabrasClave;

    /** Nivel maximo que puede verlo: 4 = todos, 2 = solo Planeamiento y Gerencia (RNF02). */
    @Column(name = "nivel_acceso", nullable = false)
    private Integer nivelAcceso;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "fuente_id")
    private Fuente fuente;
}
