package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "burbuja_conexion", uniqueConstraints = @UniqueConstraint(columnNames = {"origen_id", "destino_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BurbujaConexion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "origen_id")
    private Burbuja origen;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "destino_id")
    private Burbuja destino;
}
