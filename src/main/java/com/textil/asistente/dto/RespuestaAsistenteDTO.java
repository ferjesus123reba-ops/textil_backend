package com.textil.asistente.dto;

import java.util.List;

/**
 * Respuesta del asistente.
 * tipo: PROCEDIMIENTO, TARJETA, RESPUESTA_RESPONSABLE, PEDIDO, RESPONSABLE, SIN_RESPUESTA, CRITICA, ACLARACION, SALUDO
 * Siempre que hay datos, viene la fuente con version y fecha (RF04).
 */
public record RespuestaAsistenteDTO(Long consultaId, String tipo, String mensaje, FuenteDTO fuente, Double confianza,
                                    ProcedimientoDTO procedimiento, PedidoDTO pedido, ResponsableDTO responsable,
                                    DerivacionDTO derivacion, List<OpcionDTO> alternativas,
                                    BurbujaDTO burbuja) {}
