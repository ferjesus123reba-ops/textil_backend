package com.textil.asistente.dto;

/** Si el rol pedido es de nivel 1 o 2 la cuenta queda pendiente de aprobacion de Gerencia (RN03). */
public record RegistroRespuestaDTO(String username, boolean requiereAprobacion, String mensaje) {}
