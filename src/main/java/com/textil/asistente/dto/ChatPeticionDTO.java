package com.textil.asistente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatPeticionDTO(
        @NotBlank(message = "Escribe tu consulta")
        @Size(max = 500, message = "La consulta no puede superar los 500 caracteres") String mensaje) {}
