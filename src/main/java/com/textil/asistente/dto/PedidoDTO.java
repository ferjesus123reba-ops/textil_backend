package com.textil.asistente.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** cliente y montoUsd llegan en null cuando el perfil no puede verlos (RNF02). */
public record PedidoDTO(String codigo, String cliente, String producto, Integer cantidad, BigDecimal montoUsd,
                        LocalDate fechaEntrega, String estado, String etapaActual, String ubicacion,
                        Integer avancePct, LocalDateTime actualizadoEn, List<EtapaDTO> etapas,
                        FuenteDTO fuente, boolean datosComercialesOcultos) {}
