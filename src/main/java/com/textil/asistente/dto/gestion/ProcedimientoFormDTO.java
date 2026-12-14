package com.textil.asistente.dto.gestion;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record ProcedimientoFormDTO(
        @NotBlank(message = "Ingresa el codigo")
        @Pattern(regexp = "PRO-[A-Z]{3}-\\d{2}", message = "El codigo debe tener el formato PRO-ABC-01") String codigo,
        @NotBlank(message = "Ingresa el titulo") @Size(max = 150, message = "El titulo admite hasta 150 caracteres") String titulo,
        @NotBlank(message = "Ingresa el proceso") @Size(max = 40, message = "El proceso admite hasta 40 caracteres") String proceso,
        @NotBlank(message = "Ingresa el resumen") @Size(max = 1000, message = "El resumen admite hasta 1000 caracteres") String resumen,
        @NotBlank(message = "Ingresa al menos un paso") @Size(max = 3000, message = "Los pasos admiten hasta 3000 caracteres") String pasos,
        @NotBlank(message = "Ingresa palabras clave") @Size(max = 500, message = "Las palabras clave admiten hasta 500 caracteres") String palabrasClave,
        @NotNull(message = "Indica quien puede verlo") @Min(value = 1, message = "Nivel de acceso entre 1 y 4")
        @Max(value = 4, message = "Nivel de acceso entre 1 y 4") Integer nivelAcceso,
        @NotNull(message = "Indica la fecha de vigencia") LocalDate fechaVigencia) {}
