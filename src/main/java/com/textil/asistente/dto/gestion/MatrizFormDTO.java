package com.textil.asistente.dto.gestion;

import jakarta.validation.constraints.*;

public record MatrizFormDTO(
        @NotBlank(message = "Ingresa el tipo de incidencia") @Size(max = 100, message = "Maximo 100 caracteres") String tipoIncidencia,
        @NotBlank(message = "Ingresa el proceso") @Size(max = 40, message = "Maximo 40 caracteres") String proceso,
        @NotBlank(message = "Ingresa palabras clave") @Size(max = 500, message = "Maximo 500 caracteres") String palabrasClave,
        @NotBlank(message = "Indica la criticidad")
        @Pattern(regexp = "BAJA|MEDIA|ALTA", message = "La criticidad debe ser BAJA, MEDIA o ALTA") String criticidad,
        @NotBlank(message = "Ingresa el rol responsable") @Size(max = 80, message = "Maximo 80 caracteres") String rolResponsable,
        @NotBlank(message = "Ingresa el rol de escalamiento") @Size(max = 80, message = "Maximo 80 caracteres") String rolEscalamiento,
        @NotBlank(message = "Ingresa el contacto") @Size(max = 80, message = "Maximo 80 caracteres") String contacto,
        @NotBlank(message = "Ingresa la accion inmediata") @Size(max = 300, message = "Maximo 300 caracteres") String accionInmediata) {}
