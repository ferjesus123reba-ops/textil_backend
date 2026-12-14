package com.textil.asistente.dto;

public record ResponsableDTO(String tipoIncidencia, String proceso, String criticidad, String rolResponsable,
                             String rolEscalamiento, String contacto, String accionInmediata, FuenteDTO fuente) {}
