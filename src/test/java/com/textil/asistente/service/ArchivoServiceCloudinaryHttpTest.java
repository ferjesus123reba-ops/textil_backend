package com.textil.asistente.service;

import com.sun.net.httpserver.HttpServer;
import com.textil.asistente.exception.ReglaNegocioException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Usa el SDK real de Cloudinary contra un servidor HTTP local que imita la API (upload_prefix):
 * comprueba que el archivo viaja en multipart y que el error real de Cloudinary llega al usuario.
 */
class ArchivoServiceCloudinaryHttpTest {

    @TempDir Path carpeta;
    HttpServer servidor;
    final AtomicReference<String> ruta = new AtomicReference<>();
    final AtomicReference<String> cuerpo = new AtomicReference<>();
    volatile int estado = 200;
    volatile String respuesta = "";

    @BeforeEach
    void iniciar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", ex -> {
            ruta.set(ex.getRequestURI().getPath());
            cuerpo.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1));
            byte[] r = respuesta.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(estado, r.length);
            ex.getResponseBody().write(r);
            ex.close();
        });
        servidor.start();
    }

    @AfterEach
    void detener() { servidor.stop(0); }

    private ArchivoService servicio() throws IOException {
        String url = "cloudinary://123456:secreto@mi-nube?upload_prefix=http://127.0.0.1:" + servidor.getAddress().getPort();
        return new ArchivoService(carpeta.toString(), url, "textil-asistente");
    }

    @Test
    @DisplayName("PR23d Cloudinary (SDK real): sube la imagen en multipart a /image/upload y guarda secure_url")
    void subeConElSdkReal() throws Exception {
        respuesta = "{\"public_id\":\"textil-asistente/abc\",\"secure_url\":\"https://res.cloudinary.com/mi-nube/image/upload/v1/textil-asistente/abc.png\",\"resource_type\":\"image\"}";
        ArchivoService.Guardado g = servicio().guardar(new MockMultipartFile("archivo", "corte.png", "image/png", "PNGDATA".getBytes()));
        assertThat(ruta.get()).isEqualTo("/v1_1/mi-nube/image/upload");
        assertThat(cuerpo.get()).contains("PNGDATA").contains("name=\"api_key\"").contains("name=\"signature\"").contains("textil-asistente");
        assertThat(g.url()).startsWith("https://res.cloudinary.com/mi-nube/");
    }

    @Test
    @DisplayName("PR23e Cloudinary rechaza: el mensaje real (p. ej. Invalid Signature) llega al toast con una pista")
    void muestraElErrorReal() throws Exception {
        estado = 401;
        respuesta = "{\"error\":{\"message\":\"Invalid Signature 0a1b2c. String to sign - 'folder=textil-asistente&public_id=x&timestamp=1'.\"}}";
        assertThatThrownBy(() -> servicio().guardar(new MockMultipartFile("archivo", "a.png", "image/png", new byte[]{1})))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Invalid Signature")
                .hasMessageContaining("API_SECRET");
    }

    @Test
    @DisplayName("PR23f video va a /video/upload")
    void videoUsaResourceTypeVideo() throws Exception {
        respuesta = "{\"public_id\":\"textil-asistente/v\",\"secure_url\":\"https://res.cloudinary.com/mi-nube/video/upload/v.mp4\"}";
        servicio().guardar(new MockMultipartFile("archivo", "l.mp4", "video/mp4", new byte[]{1, 2}));
        assertThat(ruta.get()).isEqualTo("/v1_1/mi-nube/video/upload");
    }
}
