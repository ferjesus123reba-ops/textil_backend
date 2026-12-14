package com.textil.asistente.controller;

import com.textil.asistente.dto.*;
import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService service;

    @PostMapping("/login")
    public ApiResponse<LoginRespuestaDTO> login(@Valid @RequestBody LoginDTO dto) {
        return ApiResponse.ok("Autenticacion exitosa", service.login(dto));
    }

    @GetMapping("/me")
    public ApiResponse<UsuarioDTO> me() {
        return ApiResponse.ok("Usuario de la sesion", service.perfil());
    }

    @GetMapping("/usuarios-demo")
    public ApiResponse<List<UsuarioDemoDTO>> usuariosDemo() {
        return ApiResponse.ok("Usuarios de prueba", service.usuariosDemo());
    }

    @GetMapping("/roles")
    public ApiResponse<List<RolDTO>> roles() {
        return ApiResponse.ok("Roles disponibles", service.roles());
    }

    @PostMapping("/registro")
    public ApiResponse<RegistroRespuestaDTO> registro(@Valid @RequestBody RegistroDTO dto) {
        return ApiResponse.ok("Registro completado", service.registrar(dto));
    }
}
