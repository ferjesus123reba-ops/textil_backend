package com.textil.asistente.dto;

public record UsuarioDTO(Long id, String username, String nombreCompleto, String apodo, String area,
                         String rolCodigo, String rolNombre, Integer nivel) {}
