package com.textil.asistente.controller;

import com.textil.asistente.dto.ProcedimientoDTO;
import com.textil.asistente.mapper.Mapper;
import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.service.ConocimientoService;
import com.textil.asistente.service.UsuarioActualService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/procedimientos")
@RequiredArgsConstructor
public class ProcedimientoController {

    private final ConocimientoService conocimiento;
    private final UsuarioActualService usuarioActual;

    @GetMapping
    public ApiResponse<List<ProcedimientoDTO>> listar() {
        return ApiResponse.ok("Procedimientos visibles para tu perfil",
                conocimiento.procedimientosVisibles(usuarioActual.obtener()).stream().map(Mapper::procedimiento).toList());
    }
}
