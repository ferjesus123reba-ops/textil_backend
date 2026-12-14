package com.textil.asistente.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** Mismo formato de error que sis-lab: { mensaje, status, data }. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private ResponseEntity<Map<String, Object>> cuerpo(HttpStatus status, String mensaje) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("mensaje", mensaje);
        m.put("status", status.value());
        m.put("data", null);
        return ResponseEntity.status(status).body(m);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> noEncontrado(ResourceNotFoundException ex) {
        return cuerpo(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<Map<String, Object>> reglaNegocio(ReglaNegocioException ex) {
        return cuerpo(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler({AccesoDenegadoException.class, AccessDeniedException.class})
    public ResponseEntity<Map<String, Object>> accesoDenegado(RuntimeException ex) {
        return cuerpo(HttpStatus.FORBIDDEN, ex.getMessage() != null ? ex.getMessage() : "No tienes permiso para esta accion");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getDefaultMessage()).distinct().collect(Collectors.joining(". "));
        return cuerpo(HttpStatus.BAD_REQUEST, msg.isBlank() ? "Datos invalidos" : msg);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, Object>> validacionParametros(HandlerMethodValidationException ex) {
        String msg = ex.getAllValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream())
                .map(e -> e.getDefaultMessage()).distinct().collect(Collectors.joining(". "));
        return cuerpo(HttpStatus.BAD_REQUEST, msg.isBlank() ? "Datos invalidos" : msg);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> formato(Exception ex) {
        return cuerpo(HttpStatus.BAD_REQUEST, "La peticion tiene datos con formato incorrecto o incompletos");
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> archivoGrande(Exception ex) {
        return cuerpo(HttpStatus.BAD_REQUEST, "El archivo supera el tamano maximo permitido (20 MB)");
    }

    @ExceptionHandler({org.springframework.web.multipart.support.MissingServletRequestPartException.class,
            org.springframework.web.multipart.MultipartException.class})
    public ResponseEntity<Map<String, Object>> sinArchivo(Exception ex) {
        return cuerpo(HttpStatus.BAD_REQUEST, "Selecciona un archivo para subir");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integridad(DataIntegrityViolationException ex) {
        return cuerpo(HttpStatus.CONFLICT, "La operacion choca con datos existentes");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> metodo(HttpRequestMethodNotSupportedException ex) {
        return cuerpo(HttpStatus.METHOD_NOT_ALLOWED, "Metodo HTTP no permitido en esta ruta");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> rutaInexistente(NoResourceFoundException ex) {
        return cuerpo(HttpStatus.NOT_FOUND, "La ruta solicitada no existe");
    }

    @ExceptionHandler(Throwable.class)
    public ResponseEntity<Map<String, Object>> general(Throwable ex) {
        log.error("Error no controlado", ex);
        return cuerpo(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrio un error interno. Intenta nuevamente.");
    }
}
