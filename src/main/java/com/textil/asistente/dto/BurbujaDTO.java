package com.textil.asistente.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record BurbujaDTO(Long id, Long autorId, String autor, String titulo, String descripcion, String color,
                         Integer posX, Integer posY, LocalDate fechaEntrega, LocalDateTime creadoEn,
                         LocalDateTime actualizadoEn, Integer version, List<String> etiquetas, List<AdjuntoDTO> adjuntos) {}
