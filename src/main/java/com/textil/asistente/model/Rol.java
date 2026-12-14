package com.textil.asistente.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Rol con nivel de acceso (piramide). Nivel 1 = cima (Gerencia), nivel 4 = base (Operario).
 * Un nivel menor o igual tiene mas permisos. Reemplaza al enum Rol de sis-lab.
 */
@Entity
@Table(name = "rol")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Rol {
    public static final String GERENCIA = "GERENCIA";
    public static final String PLANEAMIENTO = "PLANEAMIENTO";
    public static final String SUPERVISOR = "SUPERVISOR";
    public static final String OPERARIO = "OPERARIO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false)
    private Integer nivel;

    public String getAuthority() {
        return "ROLE_" + codigo;
    }
}
