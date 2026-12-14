package com.textil.asistente.response;

/** Envoltorio de respuestas igual al de sis-lab: { mensaje, data }. */
public class ApiResponse<T> {
    private String mensaje;
    private T data;

    public ApiResponse(String mensaje, T data) {
        this.mensaje = mensaje;
        this.data = data;
    }

    public static <T> ApiResponse<T> ok(String mensaje, T data) {
        return new ApiResponse<>(mensaje, data);
    }

    public String getMensaje() { return mensaje; }
    public T getData() { return data; }
}
