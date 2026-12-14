package com.textil.asistente.dto;

import java.time.LocalDate;

public record FuenteDTO(String nombre, String tipo, String version, LocalDate fechaVigencia) {}
