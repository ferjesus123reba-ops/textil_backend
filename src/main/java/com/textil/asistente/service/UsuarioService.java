package com.textil.asistente.service;

import com.textil.asistente.dto.UsuarioPiramideDTO;
import com.textil.asistente.exception.ResourceNotFoundException;
import com.textil.asistente.model.Usuario;
import com.textil.asistente.repository.BurbujaRepository;
import com.textil.asistente.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.stream.Collectors;

import java.util.List;

/** Piramide de roles: cada usuario con su nivel de acceso dentro de la organizacion. */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BurbujaRepository burbujaRepository;
    private final UsuarioActualService usuarioActual;

    @Transactional(readOnly = true)
    public List<UsuarioPiramideDTO> piramide() {
        Usuario yo = usuarioActual.obtener();
        boolean esGerencia = yo.getRol().getNivel() == 1;
        Map<Long, Long> conteo = burbujaRepository.findAll().stream()
                .collect(Collectors.groupingBy(b -> b.getAutor().getId(), Collectors.counting()));
        return usuarioRepository.findAllByOrderByIdAsc().stream()
                .filter(u -> Boolean.TRUE.equals(u.getActivo()) || esGerencia)
                .map(u -> new UsuarioPiramideDTO(u.getId(), u.getNombreCompleto(), u.getApodo(), u.getArea(),
                        u.getRol().getNombre(), u.getRol().getNivel(), Boolean.TRUE.equals(u.getActivo()),
                        conteo.getOrDefault(u.getId(), 0L)))
                .toList();
    }

    /** Solo Gerencia (nivel 1) aprueba cuentas de nivel alto: decision humana (RN03). */
    @Transactional
    public UsuarioPiramideDTO aprobar(Long id) {
        usuarioActual.exigirNivel(1);
        Usuario u = usuarioRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        u.setActivo(true);
        usuarioRepository.save(u);
        return new UsuarioPiramideDTO(u.getId(), u.getNombreCompleto(), u.getApodo(), u.getArea(), u.getRol().getNombre(),
                u.getRol().getNivel(), true, 0);
    }
}
