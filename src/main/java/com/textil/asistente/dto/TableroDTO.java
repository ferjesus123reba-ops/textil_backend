package com.textil.asistente.dto;

import java.util.List;

/** Diagrama de burbujas de un usuario. editable = solo el dueno lo modifica. */
public record TableroDTO(Long usuarioId, String usuario, String rolNombre, Integer nivel, boolean editable,
                         List<BurbujaDTO> burbujas, List<ConexionDTO> conexiones) {}
