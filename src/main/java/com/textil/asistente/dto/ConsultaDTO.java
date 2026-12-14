package com.textil.asistente.dto;

import java.time.LocalDateTime;

public record ConsultaDTO(Long id, String usuario, String rol, String texto, String intencion, String resultado,
                          String registro, Double puntaje, String fuente, LocalDateTime creadoEn, Integer valoracion) {}
