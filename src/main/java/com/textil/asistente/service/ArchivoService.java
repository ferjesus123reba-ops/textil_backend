package com.textil.asistente.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.textil.asistente.exception.ReglaNegocioException;
import com.textil.asistente.model.Adjunto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Map;
import java.util.UUID;

/**
 * Guarda imagenes y videos de las tarjetas validando tipo y tamano.
 * Si CLOUDINARY_URL esta configurada se suben a Cloudinary; si no, a la carpeta local SUBIDAS_CARPETA.
 */
@Slf4j
@Service
public class ArchivoService {

    public static final long MAX_IMAGEN = 5L * 1024 * 1024;
    public static final long MAX_VIDEO = 20L * 1024 * 1024;
    private static final Map<String, String> PERMITIDOS = Map.of(
            "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp", "image/gif", "gif",
            "video/mp4", "mp4", "video/webm", "webm");

    private final Path carpeta;
    private final Cloudinary cloudinary;
    private final String carpetaCloudinary;

    @Autowired
    public ArchivoService(@Value("${app.subidas.carpeta:subidas}") String carpeta,
                          @Value("${app.cloudinary.url:}") String cloudinaryUrl,
                          @Value("${app.cloudinary.carpeta:textil-asistente}") String carpetaCloudinary) throws IOException {
        this(carpeta, crearCloudinary(cloudinaryUrl), carpetaCloudinary);
    }

    /**
     * Acepta el valor tal como se copia del panel de Cloudinary, incluso con el prefijo "CLOUDINARY_URL=" o entre comillas.
     * Si el formato no es valido no tumba el arranque: avisa en el log y usa la carpeta local.
     */
    static Cloudinary crearCloudinary(String valor) {
        String url = limpiarUrl(valor);
        if (url == null) return null;
        if (!url.matches("cloudinary://[^:@/\\s]+:[^@\\s]+@[^/?\\s]+(\\?\\S*)?")) {
            log.error("CLOUDINARY_URL no tiene el formato cloudinary://API_KEY:API_SECRET@CLOUD_NAME. "
                    + "Las imagenes y videos se guardaran en la carpeta local hasta que se corrija.");
            return null;
        }
        try {
            return new Cloudinary(url);
        } catch (Exception e) {
            log.error("CLOUDINARY_URL invalida ({}). Se usara la carpeta local.", e.getMessage());
            return null;
        }
    }

    /** Mensaje real de Cloudinary con una pista de como corregirlo. */
    static String causaCloudinary(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getMessage() == null) t = t.getCause();
        String msg = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
        if (msg.length() > 160) msg = msg.substring(0, 160) + "...";
        String m = msg.toLowerCase(java.util.Locale.ROOT);
        String pista = "";
        if (m.contains("signature")) pista = " (revisa el API_SECRET de CLOUDINARY_URL y que la hora del equipo sea correcta)";
        else if (m.contains("api_key") || m.contains("api key")) pista = " (revisa el API_KEY de CLOUDINARY_URL)";
        else if (m.contains("cloud_name") || m.contains("cloud name")) pista = " (revisa el CLOUD_NAME, lo que va despues de @)";
        else if (m.contains("stale")) pista = " (la hora de tu equipo esta desfasada; sincronizala)";
        else if (m.contains("file size") || m.contains("too large")) pista = " (el archivo supera el limite de tu plan de Cloudinary)";
        else if (t instanceof java.net.UnknownHostException || t instanceof java.net.ConnectException
                || m.contains("timed out") || m.contains("connect")) pista = " (no hay conexion con api.cloudinary.com)";
        return msg + pista;
    }

    static String limpiarUrl(String valor) {
        if (valor == null) return null;
        String v = valor.trim();
        if (v.regionMatches(true, 0, "CLOUDINARY_URL=", 0, 15)) v = v.substring(15).trim();
        if (v.length() >= 2 && (v.startsWith("\"") && v.endsWith("\"") || v.startsWith("'") && v.endsWith("'"))) {
            v = v.substring(1, v.length() - 1).trim();
        }
        return v.isEmpty() ? null : v;
    }

    ArchivoService(String carpeta, Cloudinary cloudinary, String carpetaCloudinary) throws IOException {
        this.carpeta = Paths.get(carpeta).toAbsolutePath().normalize();
        Files.createDirectories(this.carpeta);
        this.cloudinary = cloudinary;
        this.carpetaCloudinary = carpetaCloudinary;
        log.info("Imagenes y videos: {}", cloudinary != null
                ? "Cloudinary (cuenta " + cloudinary.config.cloudName + ", carpeta " + carpetaCloudinary + ")"
                : "carpeta local " + this.carpeta);
    }

    /** archivo = nombre local o public_id de Cloudinary; url = URL publica de Cloudinary (null si es local). */
    public record Guardado(String archivo, String url, String tipo, String contentType, long tamano) {}

    public boolean usaCloudinary() { return cloudinary != null; }

    public Guardado guardar(MultipartFile f) {
        if (f == null || f.isEmpty()) throw new ReglaNegocioException("Selecciona un archivo");
        String ct = f.getContentType() == null ? "" : f.getContentType().toLowerCase();
        String ext = PERMITIDOS.get(ct);
        if (ext == null) throw new ReglaNegocioException("Solo se permiten imagenes (jpg, png, webp, gif) o videos (mp4, webm)");
        boolean video = ct.startsWith("video/");
        if (f.getSize() > (video ? MAX_VIDEO : MAX_IMAGEN)) {
            throw new ReglaNegocioException(video ? "El video no puede superar 20 MB" : "La imagen no puede superar 5 MB");
        }
        String tipo = video ? "VIDEO" : "IMAGEN";
        String id = UUID.randomUUID().toString();
        if (cloudinary != null) {
            try {
                Map<?, ?> r = cloudinary.uploader().upload(f.getBytes(), ObjectUtils.asMap(
                        "public_id", id, "folder", carpetaCloudinary, "resource_type", video ? "video" : "image"));
                return new Guardado(String.valueOf(r.get("public_id")), String.valueOf(r.get("secure_url")), tipo, ct, f.getSize());
            } catch (Exception e) {
                log.error("Fallo la subida a Cloudinary (cuenta {}): {}", cloudinary.config.cloudName, e.getMessage(), e);
                throw new ReglaNegocioException("Cloudinary rechazo el archivo: " + causaCloudinary(e));
            }
        }
        String nombre = id + "." + ext;
        try (InputStream in = f.getInputStream()) {
            Files.copy(in, carpeta.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ReglaNegocioException("No se pudo guardar el archivo");
        }
        return new Guardado(nombre, null, tipo, ct, f.getSize());
    }

    public Path ruta(String archivo) {
        Path p = carpeta.resolve(archivo).normalize();
        if (!p.startsWith(carpeta)) throw new ReglaNegocioException("Archivo invalido");
        return p;
    }

    public void borrar(Adjunto a) {
        if (a.getUrl() != null) {
            if (cloudinary == null) return;
            try {
                cloudinary.uploader().destroy(a.getArchivo(), ObjectUtils.asMap(
                        "resource_type", "VIDEO".equals(a.getTipo()) ? "video" : "image"));
            } catch (Exception e) {
                log.warn("No se pudo borrar {} de Cloudinary: {}", a.getArchivo(), e.getMessage());
            }
            return;
        }
        try { Files.deleteIfExists(ruta(a.getArchivo())); } catch (IOException ignored) { }
    }
}
