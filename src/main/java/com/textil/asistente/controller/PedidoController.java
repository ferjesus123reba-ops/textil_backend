package com.textil.asistente.controller;

import com.textil.asistente.dto.PedidoDTO;
import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.service.PedidoService;
import com.textil.asistente.service.UsuarioActualService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService service;
    private final UsuarioActualService usuarioActual;

    @GetMapping
    public ApiResponse<List<PedidoDTO>> listar() {
        return ApiResponse.ok("Pedidos", service.listar(usuarioActual.obtener()));
    }

    @GetMapping("/{codigo}")
    public ApiResponse<PedidoDTO> obtener(@PathVariable String codigo) {
        return ApiResponse.ok("Pedido", service.obtener(codigo, usuarioActual.obtener()));
    }
}
