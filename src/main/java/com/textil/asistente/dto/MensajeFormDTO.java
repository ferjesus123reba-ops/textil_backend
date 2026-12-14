package com.textil.asistente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** hiloId null = mensaje nuevo (debe mencionar con @apodo); con hiloId = respuesta en el hilo. */
public record MensajeFormDTO(
        @NotBlank(message = "Escribe un mensaje") @Size(max = 500, message = "El mensaje no puede superar los 500 caracteres") String texto,
        Long hiloId) {}
