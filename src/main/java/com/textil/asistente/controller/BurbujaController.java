package com.textil.asistente.controller;

import com.textil.asistente.dto.*;
import com.textil.asistente.model.Adjunto;
import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.service.ArchivoService;
import com.textil.asistente.service.BurbujaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BurbujaController {

    private final BurbujaService service;
    private final ArchivoService archivos;

    @GetMapping("/tableros")
    public ApiResponse<List<UsuarioPiramideDTO>> tableros() {
        return ApiResponse.ok("Tableros visibles", service.tablerosVisibles());
    }

    /** Sin usuarioId devuelve el tablero propio. */
    @GetMapping("/tablero")
    public ApiResponse<TableroDTO> tablero(@RequestParam(required = false) Long usuarioId) {
        return ApiResponse.ok("Tablero", service.tablero(usuarioId));
    }

    @PostMapping("/burbujas")
    public ApiResponse<BurbujaDTO> crear(@Valid @RequestBody BurbujaFormDTO dto) {
        return ApiResponse.ok("Burbuja creada", service.crear(dto));
    }

    @PutMapping("/burbujas/{id}")
    public ApiResponse<BurbujaDTO> editar(@PathVariable Long id, @Valid @RequestBody BurbujaFormDTO dto) {
        return ApiResponse.ok("Tarjeta actualizada", service.editar(id, dto));
    }

    @PatchMapping("/burbujas/{id}/posicion")
    public ApiResponse<BurbujaDTO> mover(@PathVariable Long id, @Valid @RequestBody PosicionDTO dto) {
        return ApiResponse.ok("Posicion guardada", service.mover(id, dto));
    }

    @DeleteMapping("/burbujas/{id}")
    public ApiResponse<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ApiResponse.ok("Burbuja eliminada", null);
    }

    @PostMapping(value = "/burbujas/{id}/adjuntos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<BurbujaDTO> adjuntar(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        return ApiResponse.ok("Archivo agregado", service.adjuntar(id, archivo));
    }

    @DeleteMapping("/adjuntos/{id}")
    public ApiResponse<BurbujaDTO> quitarAdjunto(@PathVariable Long id) {
        return ApiResponse.ok("Archivo eliminado", service.quitarAdjunto(id));
    }

    @GetMapping("/adjuntos/{id}")
    public ResponseEntity<Resource> descargar(@PathVariable Long id) {
        Adjunto a = service.adjuntoVisible(id);
        if (a.getUrl() != null) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.FOUND)
                    .location(java.net.URI.create(a.getUrl())).build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.getContentType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(new FileSystemResource(archivos.ruta(a.getArchivo())));
    }

    @PostMapping("/conexiones")
    public ApiResponse<ConexionDTO> conectar(@Valid @RequestBody ConexionFormDTO dto) {
        return ApiResponse.ok("Burbujas conectadas", service.conectar(dto));
    }

    @DeleteMapping("/conexiones/{id}")
    public ApiResponse<Void> desconectar(@PathVariable Long id) {
        service.desconectar(id);
        return ApiResponse.ok("Conexion eliminada", null);
    }
}
