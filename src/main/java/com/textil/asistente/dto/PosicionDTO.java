package com.textil.asistente.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PosicionDTO(@NotNull @Min(0) @Max(4000) Integer posX, @NotNull @Min(0) @Max(4000) Integer posY) {}
