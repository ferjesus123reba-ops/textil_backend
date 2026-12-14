package com.textil.asistente.dto.gestion;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PedidoFormDTO(
        @NotBlank(message = "Ingresa el codigo")
        @Pattern(regexp = "PED-\\d{4}-\\d{4}", message = "El codigo debe tener el formato PED-2026-0001") String codigo,
        @NotBlank(message = "Ingresa el cliente") @Size(max = 80, message = "El cliente admite hasta 80 caracteres") String cliente,
        @NotBlank(message = "Ingresa el producto") @Size(max = 120, message = "El producto admite hasta 120 caracteres") String producto,
        @NotNull(message = "Ingresa la cantidad") @Min(value = 1, message = "La cantidad debe ser mayor a 0")
        @Max(value = 1_000_000, message = "La cantidad es demasiado grande") Integer cantidad,
        @DecimalMin(value = "0.0", message = "El monto no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Monto invalido") BigDecimal montoUsd,
        @NotNull(message = "Ingresa la fecha de entrega") LocalDate fechaEntrega,
        @Size(max = 80, message = "La ubicacion admite hasta 80 caracteres") String ubicacion,
        boolean retrasado) {}
