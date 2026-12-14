package com.textil.asistente.dto.gestion;

import com.textil.asistente.dto.FuenteDTO;

public record ProcedimientoGestionDTO(Long id, String codigo, String titulo, String proceso, String resumen, String pasos,
                                      String palabrasClave, Integer nivelAcceso, FuenteDTO fuente) {}
