package com.textil.asistente.dto;

import java.util.List;

public record ProcedimientoDTO(Long id, String codigo, String titulo, String proceso, String resumen,
                               List<String> pasos, FuenteDTO fuente) {}
