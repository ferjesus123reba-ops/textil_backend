package com.textil.asistente.dto.gestion;

import com.textil.asistente.dto.FuenteDTO;

public record MatrizDTO(Long id, String tipoIncidencia, String proceso, String palabrasClave, String criticidad,
                        String rolResponsable, String rolEscalamiento, String contacto, String accionInmediata,
                        FuenteDTO fuente) {}
