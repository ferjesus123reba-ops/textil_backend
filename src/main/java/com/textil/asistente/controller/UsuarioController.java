package com.textil.asistente.controller;

import com.textil.asistente.dto.UsuarioPiramideDTO;
import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService service;

    @GetMapping
    public ApiResponse<List<UsuarioPiramideDTO>> piramide() {
        return ApiResponse.ok("Usuarios por nivel", service.piramide());
    }

    @PatchMapping("/{id}/aprobar")
    public ApiResponse<UsuarioPiramideDTO> aprobar(@PathVariable Long id) {
        return ApiResponse.ok("Cuenta aprobada", service.aprobar(id));
    }
}
