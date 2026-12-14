package com.textil.asistente.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public record BurbujaFormDTO(
        @NotBlank(message = "La burbuja necesita un nombre") @Size(max = 80, message = "Nombre: maximo 80 caracteres") String titulo,
        @Size(max = 1000, message = "Descripcion: maximo 1000 caracteres") String descripcion,
        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Color invalido") String color,
        @Min(value = 0, message = "Posicion invalida") @Max(value = 4000, message = "Posicion invalida") Integer posX,
        @Min(value = 0, message = "Posicion invalida") @Max(value = 4000, message = "Posicion invalida") Integer posY,
        LocalDate fechaEntrega,
        @Size(max = 8, message = "Maximo 8 etiquetas") List<@Size(max = 30, message = "Etiqueta: maximo 30 caracteres") String> etiquetas) {}
