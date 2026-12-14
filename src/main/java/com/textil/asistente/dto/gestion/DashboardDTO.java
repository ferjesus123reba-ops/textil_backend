package com.textil.asistente.dto.gestion;

import com.textil.asistente.dto.ConsultaDTO;
import com.textil.asistente.dto.PedidoDTO;

import java.util.List;
import java.util.Map;

/** Panel de planeamiento: estado de pedidos y calidad de las respuestas del asistente. */
public record DashboardDTO(
        long pedidos, Map<String, Long> porEtapa, Map<String, Long> porEstado,
        List<PedidoDTO> atrasados, List<PedidoDTO> porVencer,
        long consultas, long respondidas, long sinRespuesta, long criticas, long derivacionesPendientes,
        long utiles, long noUtiles, List<ConsultaDTO> ultimasSinRespuesta, List<ConsultaDTO> ultimasNoUtiles) {}
