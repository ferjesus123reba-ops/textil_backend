package com.textil.asistente.dto;

import java.time.LocalDate;

public record EtapaDTO(String etapa, Integer orden, String estado, Integer avancePct, LocalDate inicio, LocalDate fin) {}
