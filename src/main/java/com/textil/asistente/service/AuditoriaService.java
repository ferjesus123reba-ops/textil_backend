package com.textil.asistente.service;

import com.textil.asistente.dto.ConsultaDTO;
import com.textil.asistente.dto.ResumenDTO;
import com.textil.asistente.mapper.Mapper;
import com.textil.asistente.model.Consulta;
import com.textil.asistente.model.Derivacion;
import com.textil.asistente.model.Usuario;
import com.textil.asistente.repository.ConsultaRepository;
import com.textil.asistente.repository.DerivacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** RN01: toda consulta queda registrada con lo que se uso para responder. */
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final ConsultaRepository consultaRepository;
    private final DerivacionRepository derivacionRepository;
    private final UsuarioActualService usuarioActual;

    @Transactional
    public Consulta registrar(Consulta c) {
        return consultaRepository.save(c);
    }

    /** Supervisor o superior ve todo; Operario solo sus consultas. */
    @Transactional(readOnly = true)
    public List<ConsultaDTO> historial() {
        Usuario u = usuarioActual.obtener();
        List<Consulta> lista = UsuarioActualService.tieneNivel(u, UsuarioActualService.NIVEL_SUPERVISOR)
                ? consultaRepository.findTop200ByOrderByCreadoEnDesc()
                : consultaRepository.findTop200ByUsuarioOrderByCreadoEnDesc(u);
        return lista.stream().map(Mapper::consulta).toList();
    }

    /** Solo quien hizo la consulta puede valorar la respuesta (RN01: el feedback queda en la trazabilidad). */
    @Transactional
    public ConsultaDTO valorar(Long id, boolean util) {
        Usuario u = usuarioActual.obtener();
        Consulta c = consultaRepository.findById(id)
                .orElseThrow(() -> new com.textil.asistente.exception.ResourceNotFoundException("Consulta no encontrada"));
        if (!c.getUsuario().getId().equals(u.getId())) {
            throw new com.textil.asistente.exception.AccesoDenegadoException("Solo puedes valorar tus propias consultas");
        }
        c.setValoracion(util ? 1 : -1);
        return Mapper.consulta(consultaRepository.save(c));
    }

    @Transactional(readOnly = true)
    public ResumenDTO resumen() {
        usuarioActual.exigirNivel(UsuarioActualService.NIVEL_SUPERVISOR);
        List<Consulta> todas = consultaRepository.findAll();
        return new ResumenDTO(todas.size(),
                todas.stream().filter(c -> "RESPONDIDA".equals(c.getResultado())).count(),
                todas.stream().filter(c -> "DERIVADA".equals(c.getResultado())).count(),
                todas.stream().filter(c -> "SIN_RESPUESTA".equals(c.getResultado())).count(),
                todas.stream().filter(c -> "CRITICA".equals(c.getResultado())).count(),
                derivacionRepository.countByEstado(Derivacion.PENDIENTE));
    }
}
