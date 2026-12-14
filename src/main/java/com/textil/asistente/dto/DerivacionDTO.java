package com.textil.asistente.dto;

import java.time.LocalDateTime;

public record DerivacionDTO(Long id, Long consultaId, String consulta, String solicitante, String areaSolicitante,
                            String rolDestino, String motivo, boolean critica, String estado, String atendidoPor,
                            String comentario, LocalDateTime creadoEn, LocalDateTime atendidoEn,
                            boolean vistoSolicitante, boolean compartida) {}
