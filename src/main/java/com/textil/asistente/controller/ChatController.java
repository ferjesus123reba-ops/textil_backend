package com.textil.asistente.controller;

import com.textil.asistente.dto.ChatPeticionDTO;
import com.textil.asistente.dto.RespuestaAsistenteDTO;
import com.textil.asistente.response.ApiResponse;
import com.textil.asistente.service.AsistenteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final AsistenteService service;

    @PostMapping
    public ApiResponse<RespuestaAsistenteDTO> preguntar(@Valid @RequestBody ChatPeticionDTO dto) {
        return ApiResponse.ok("Respuesta del asistente", service.responder(dto.mensaje()));
    }
}
