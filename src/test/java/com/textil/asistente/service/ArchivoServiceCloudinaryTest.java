package com.textil.asistente.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.textil.asistente.model.Adjunto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Con CLOUDINARY_URL el archivo se sube a Cloudinary (simulado con Mockito) y no se escribe en disco. */
class ArchivoServiceCloudinaryTest {

    @TempDir Path carpeta;

    @Test
    @DisplayName("PR23 Cloudinary: sube imagenes y videos con su resource_type, guarda la URL y los borra")
    @SuppressWarnings("unchecked")
    void subeYBorraEnCloudinary() throws Exception {
        Cloudinary cloudinary = new Cloudinary("cloudinary://123:secreto@demo-textil");
        Uploader uploader = mock(Uploader.class);
        Cloudinary espia = spy(cloudinary);
        doReturn(uploader).when(espia).uploader();
        when(uploader.upload(any(byte[].class), anyMap())).thenAnswer(inv -> {
            Map<String, Object> op = inv.getArgument(1);
            String pid = op.get("folder") + "/" + op.get("public_id");
            return Map.of("public_id", pid, "secure_url", "https://res.cloudinary.com/demo-textil/" + op.get("resource_type") + "/upload/" + pid);
        });

        ArchivoService s = new ArchivoService(carpeta.toString(), espia, "textil-asistente");
        assertThat(s.usaCloudinary()).isTrue();

        ArchivoService.Guardado img = s.guardar(new MockMultipartFile("archivo", "corte.png", "image/png", new byte[]{1, 2, 3}));
        assertThat(img.url()).startsWith("https://res.cloudinary.com/demo-textil/image/upload/textil-asistente/");
        assertThat(img.archivo()).startsWith("textil-asistente/");
        assertThat(img.tipo()).isEqualTo("IMAGEN");

        ArchivoService.Guardado vid = s.guardar(new MockMultipartFile("archivo", "linea.mp4", "video/mp4", new byte[]{4, 5}));
        assertThat(vid.url()).contains("/video/upload/");
        assertThat(carpeta.toFile().list()).isEmpty();

        s.borrar(Adjunto.builder().archivo(vid.archivo()).url(vid.url()).tipo("VIDEO").build());
        verify(uploader).destroy(eq(vid.archivo()), argThat(m -> "video".equals(m.get("resource_type"))));
    }

    @Test
    @DisplayName("PR23b sin CLOUDINARY_URL los archivos quedan en la carpeta local")
    void sinCloudinaryUsaDisco() throws Exception {
        ArchivoService s = new ArchivoService(carpeta.toString(), "", "textil-asistente");
        assertThat(s.usaCloudinary()).isFalse();
        ArchivoService.Guardado g = s.guardar(new MockMultipartFile("archivo", "a.png", "image/png", new byte[]{1}));
        assertThat(g.url()).isNull();
        assertThat(carpeta.resolve(g.archivo())).exists();
    }

    @Test
    @DisplayName("PR23c CLOUDINARY_URL tolera el prefijo y las comillas; un valor invalido no tumba el arranque")
    void toleraValoresMalPegados() throws Exception {
        assertThat(ArchivoService.limpiarUrl("CLOUDINARY_URL=cloudinary://1:x@demo")).isEqualTo("cloudinary://1:x@demo");
        assertThat(ArchivoService.limpiarUrl(" \"cloudinary://1:x@demo\" ")).isEqualTo("cloudinary://1:x@demo");
        assertThat(ArchivoService.limpiarUrl("   ")).isNull();
        assertThat(ArchivoService.crearCloudinary("CLOUDINARY_URL=cloudinary://123:secreto@mi-nube").config.cloudName).isEqualTo("mi-nube");
        assertThat(ArchivoService.crearCloudinary("https://cloudinary.com/console")).isNull();
        assertThat(new ArchivoService(carpeta.toString(), "API_KEY=123", "x").usaCloudinary()).isFalse();
    }
}
