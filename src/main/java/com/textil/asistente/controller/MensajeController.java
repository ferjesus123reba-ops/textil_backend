package com.textil.asistente.controller;

import com.textil.asistente.dto.MensajeDTO;
import com.textil.asistente.dto.MensajeFormDTO;
import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.service.MensajeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/mensajes")
@RequiredArgsConstructor
public class MensajeController {

    private final MensajeService service;

    @GetMapping
    public ApiResponse<List<MensajeDTO>> misHilos() {
        return ApiResponse.ok("Conversaciones", service.misHilos());
    }

    @PostMapping
    public ApiResponse<MensajeDTO> enviar(@Valid @RequestBody MensajeFormDTO dto) {
        return ApiResponse.ok("Mensaje enviado", service.enviar(dto));
    }
}
