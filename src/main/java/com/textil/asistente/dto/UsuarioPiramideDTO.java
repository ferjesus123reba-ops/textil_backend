package com.textil.asistente.dto;

public record UsuarioPiramideDTO(Long id, String nombreCompleto, String apodo, String area, String rolNombre,
                                 Integer nivel, boolean activo, long burbujas) {}
