package com.textil.asistente.dto.gestion;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EtapaFormDTO(
        @NotNull(message = "Ingresa el avance") @Min(value = 0, message = "El avance va de 0 a 100")
        @Max(value = 100, message = "El avance va de 0 a 100") Integer avancePct,
        @Size(max = 80, message = "La ubicacion admite hasta 80 caracteres") String ubicacion) {}
