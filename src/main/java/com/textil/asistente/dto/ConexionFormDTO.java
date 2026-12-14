package com.textil.asistente.dto;

import jakarta.validation.constraints.NotNull;

public record ConexionFormDTO(@NotNull(message = "Falta la burbuja de origen") Long origenId,
                              @NotNull(message = "Falta la burbuja de destino") Long destinoId) {}
