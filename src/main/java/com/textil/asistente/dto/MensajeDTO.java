package com.textil.asistente.dto;

import java.time.LocalDateTime;
import java.util.List;

public record MensajeDTO(Long id, Long autorId, String autor, String autorApodo, String texto, LocalDateTime creadoEn,
                         List<String> involucrados, List<MensajeDTO> respuestas) {}
