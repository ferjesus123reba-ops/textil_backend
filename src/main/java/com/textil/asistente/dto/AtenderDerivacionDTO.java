package com.textil.asistente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** compartir: si es true (o no se envia, en casos no criticos) la respuesta pasa a ser conocimiento citable. */
public record AtenderDerivacionDTO(
        @NotBlank(message = "El comentario es obligatorio para cerrar una derivacion")
        @Size(max = 500, message = "El comentario no puede superar los 500 caracteres") String comentario,
        Boolean compartir) {}
