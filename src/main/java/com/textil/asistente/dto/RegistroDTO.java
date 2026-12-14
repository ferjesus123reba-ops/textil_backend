package com.textil.asistente.dto;

import jakarta.validation.constraints.*;

/** Registro en 3 etapas: (1) datos personales, (2) contacto, (3) rol y clave. */
public record RegistroDTO(
        @NotBlank(message = "Ingresa tus nombres") @Size(max = 60, message = "Nombres: maximo 60 caracteres")
        @Pattern(regexp = "^[\\p{L} '.-]+$", message = "Los nombres solo pueden tener letras") String nombres,
        @NotBlank(message = "Ingresa tus apellidos") @Size(max = 60, message = "Apellidos: maximo 60 caracteres")
        @Pattern(regexp = "^[\\p{L} '.-]+$", message = "Los apellidos solo pueden tener letras") String apellidos,
        @NotBlank(message = "Ingresa un apodo")
        @Pattern(regexp = "^[a-zA-Z0-9_.]{3,20}$", message = "El apodo debe tener de 3 a 20 letras, numeros, punto o guion bajo, sin @ ni espacios") String apodo,
        @NotBlank(message = "Ingresa tu correo") @Email(message = "El correo no es valido") @Size(max = 100) String email,
        @NotBlank(message = "Ingresa tu celular")
        @Pattern(regexp = "^9\\d{8}$", message = "El celular debe tener 9 digitos y empezar con 9") String celular,
        @NotNull(message = "Elige un rol") Long rolId,
        @Size(max = 40, message = "Area: maximo 40 caracteres") String area,
        @NotBlank(message = "Ingresa una contrasena")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,60}$", message = "La contrasena debe tener al menos 8 caracteres, con letras y numeros") String password,
        @NotBlank(message = "Confirma la contrasena") String confirmar) {}
