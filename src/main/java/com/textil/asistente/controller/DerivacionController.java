package com.textil.asistente.controller;

import com.textil.asistente.dto.AtenderDerivacionDTO;
import com.textil.asistente.dto.DerivacionDTO;
import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.service.DerivacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/derivaciones")
@RequiredArgsConstructor
public class DerivacionController {

    private final DerivacionService service;

    @GetMapping
    public ApiResponse<List<DerivacionDTO>> listar(@RequestParam(required = false) String estado) {
        return ApiResponse.ok("Derivaciones", service.listar(estado));
    }

    @GetMapping("/mias")
    public ApiResponse<List<DerivacionDTO>> mias() {
        return ApiResponse.ok("Tus consultas derivadas", service.mias());
    }

    @GetMapping("/mias/nuevas")
    public ApiResponse<List<DerivacionDTO>> nuevas() {
        return ApiResponse.ok("Respuestas nuevas", service.respuestasNuevas());
    }

    @PatchMapping("/mias/vistas")
    public ApiResponse<Integer> marcarVistas() {
        return ApiResponse.ok("Respuestas marcadas como vistas", service.marcarVistas());
    }

    @PatchMapping("/{id}/atender")
    public ApiResponse<DerivacionDTO> atender(@PathVariable Long id, @Valid @RequestBody AtenderDerivacionDTO dto) {
        return ApiResponse.ok("Derivacion atendida", service.atender(id, dto));
    }
}
