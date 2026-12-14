package com.textil.asistente.dto.gestion;

import jakarta.validation.constraints.NotNull;

/** Feedback de la persona sobre una respuesta del asistente: util (true) o no util (false). */
public record ValoracionDTO(@NotNull(message = "Indica si la respuesta fue util") Boolean util) {}
