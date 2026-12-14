package com.textil.asistente.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginDTO(
        @NotBlank(message = "Ingresa tu usuario o correo") String username,
        @NotBlank(message = "Ingresa tu contrasena") String password) {}
