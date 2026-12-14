package com.textil.asistente.controller;

import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.dto.PedidoDTO;
import com.textil.asistente.dto.gestion.*;
import com.textil.asistente.service.GestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Carga y mantenimiento de datos (Supervisor, Planeamiento y Gerencia) y panel de planeamiento. */
@RestController
@RequestMapping("/api/gestion")
@RequiredArgsConstructor
public class GestionController {

    private final GestionService service;

    @GetMapping("/procedimientos")
    public ApiResponse<List<ProcedimientoGestionDTO>> procedimientos() {
        return ApiResponse.ok("Procedimientos", service.procedimientos());
    }

    @PostMapping("/procedimientos")
    public ApiResponse<ProcedimientoGestionDTO> crearProcedimiento(@Valid @RequestBody ProcedimientoFormDTO dto) {
        return ApiResponse.ok("Procedimiento creado (version 1.0)", service.crearProcedimiento(dto));
    }

    @PutMapping("/procedimientos/{id}")
    public ApiResponse<ProcedimientoGestionDTO> editarProcedimiento(@PathVariable Long id, @Valid @RequestBody ProcedimientoFormDTO dto) {
        ProcedimientoGestionDTO p = service.editarProcedimiento(id, dto);
        return ApiResponse.ok("Procedimiento actualizado a la version " + p.fuente().version(), p);
    }

    @DeleteMapping("/procedimientos/{id}")
    public ApiResponse<Void> eliminarProcedimiento(@PathVariable Long id) {
        service.eliminarProcedimiento(id);
        return ApiResponse.ok("Procedimiento eliminado", null);
    }

    @PostMapping("/pedidos")
    public ApiResponse<PedidoDTO> crearPedido(@Valid @RequestBody PedidoFormDTO dto) {
        return ApiResponse.ok("Pedido creado", service.crearPedido(dto));
    }

    @PutMapping("/pedidos/{codigo}")
    public ApiResponse<PedidoDTO> editarPedido(@PathVariable String codigo, @Valid @RequestBody PedidoFormDTO dto) {
        return ApiResponse.ok("Pedido actualizado", service.editarPedido(codigo, dto));
    }

    @PutMapping("/pedidos/{codigo}/etapas/{orden}")
    public ApiResponse<PedidoDTO> avanzarEtapa(@PathVariable String codigo, @PathVariable int orden, @Valid @RequestBody EtapaFormDTO dto) {
        return ApiResponse.ok("Avance registrado", service.avanzarEtapa(codigo, orden, dto));
    }

    @DeleteMapping("/pedidos/{codigo}")
    public ApiResponse<Void> eliminarPedido(@PathVariable String codigo) {
        service.eliminarPedido(codigo);
        return ApiResponse.ok("Pedido eliminado", null);
    }

    @GetMapping("/matriz")
    public ApiResponse<List<MatrizDTO>> matriz() {
        return ApiResponse.ok("Matriz de responsabilidades", service.matriz());
    }

    @PostMapping("/matriz")
    public ApiResponse<MatrizDTO> crearMatriz(@Valid @RequestBody MatrizFormDTO dto) {
        return ApiResponse.ok("Responsable registrado", service.crearMatriz(dto));
    }

    @PutMapping("/matriz/{id}")
    public ApiResponse<MatrizDTO> editarMatriz(@PathVariable Long id, @Valid @RequestBody MatrizFormDTO dto) {
        return ApiResponse.ok("Responsable actualizado", service.editarMatriz(id, dto));
    }

    @DeleteMapping("/matriz/{id}")
    public ApiResponse<Void> eliminarMatriz(@PathVariable Long id) {
        service.eliminarMatriz(id);
        return ApiResponse.ok("Registro eliminado", null);
    }

    @GetMapping("/dashboard")
    public ApiResponse<DashboardDTO> dashboard() {
        return ApiResponse.ok("Panel de planeamiento", service.dashboard());
    }
}
