package com.textil.asistente.controller;

import com.textil.asistente.dto.ConsultaDTO;
import com.textil.asistente.dto.ResumenDTO;
import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.service.AuditoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/consultas")
@RequiredArgsConstructor
public class ConsultaController {

    private final AuditoriaService service;

    @GetMapping
    public ApiResponse<List<ConsultaDTO>> historial() {
        return ApiResponse.ok("Historial de consultas", service.historial());
    }

    @PatchMapping("/{id}/valoracion")
    public ApiResponse<ConsultaDTO> valorar(@PathVariable Long id,
                                            @jakarta.validation.Valid @RequestBody com.textil.asistente.dto.gestion.ValoracionDTO dto) {
        return ApiResponse.ok(dto.util() ? "Gracias, nos ayuda a mejorar" : "Gracias, revisaremos esta respuesta",
                service.valorar(id, dto.util()));
    }

    @GetMapping("/resumen")
    public ApiResponse<ResumenDTO> resumen() {
        return ApiResponse.ok("Resumen", service.resumen());
    }
}
