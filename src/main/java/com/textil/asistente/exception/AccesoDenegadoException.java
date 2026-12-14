package com.textil.asistente.exception;

/** El perfil no tiene permiso (HTTP 403, RNF02). */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
