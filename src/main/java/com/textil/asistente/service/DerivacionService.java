package com.textil.asistente.service;

import com.textil.asistente.dto.AtenderDerivacionDTO;
import com.textil.asistente.dto.DerivacionDTO;
import com.textil.asistente.exception.ReglaNegocioException;
import com.textil.asistente.exception.ResourceNotFoundException;
import com.textil.asistente.mapper.Mapper;
import com.textil.asistente.model.Consulta;
import com.textil.asistente.model.Derivacion;
import com.textil.asistente.model.Usuario;
import com.textil.asistente.repository.DerivacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** RF05 y RN03: el caso pasa a una persona; solo una persona lo cierra, con comentario. */
@Service
@RequiredArgsConstructor
public class DerivacionService {

    private final DerivacionRepository derivacionRepository;
    private final UsuarioActualService usuarioActual;

    @Transactional
    public Derivacion crear(Consulta consulta, String rolDestino, String motivo, boolean critica) {
        return derivacionRepository.save(Derivacion.builder()
                .consulta(consulta).rolDestino(rolDestino).motivo(motivo).critica(critica)
                .estado(Derivacion.PENDIENTE).vistoSolicitante(false).compartida(false).build());
    }

    @Transactional(readOnly = true)
    public List<DerivacionDTO> listar(String estado) {
        usuarioActual.exigirNivel(UsuarioActualService.NIVEL_SUPERVISOR);
        List<Derivacion> lista = (estado == null || estado.isBlank())
                ? derivacionRepository.findAllByOrderByCreadoEnDesc()
                : derivacionRepository.findByEstadoOrderByCreadoEnDesc(estado.trim().toUpperCase());
        return lista.stream().map(Mapper::derivacion).toList();
    }

    @Transactional
    public DerivacionDTO atender(Long id, AtenderDerivacionDTO dto) {
        Usuario u = usuarioActual.exigirNivel(UsuarioActualService.NIVEL_SUPERVISOR);
        Derivacion d = derivacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la derivacion " + id));
        if (Derivacion.ATENDIDA.equals(d.getEstado())) {
            throw new ReglaNegocioException("La derivacion ya fue atendida");
        }
        d.setEstado(Derivacion.ATENDIDA);
        d.setAtendidoPor(u);
        d.setComentario(dto.comentario().trim());
        d.setAtendidoEn(LocalDateTime.now());
        d.setVistoSolicitante(false);
        // Una decision critica es un caso puntual: no se reutiliza como respuesta general
        boolean compartir = dto.compartir() == null ? !Boolean.TRUE.equals(d.getCritica()) : dto.compartir();
        d.setCompartida(compartir && !Boolean.TRUE.equals(d.getCritica()));
        return Mapper.derivacion(derivacionRepository.save(d));
    }

    /** Las consultas derivadas del usuario actual, con su estado y la respuesta del responsable. */
    @Transactional(readOnly = true)
    public List<DerivacionDTO> mias() {
        return derivacionRepository.findByConsultaUsuarioOrderByCreadoEnDesc(usuarioActual.obtener())
                .stream().map(Mapper::derivacion).toList();
    }

    /** Respuestas que el solicitante aun no vio (aviso en el menu y en el chat). */
    @Transactional(readOnly = true)
    public List<DerivacionDTO> respuestasNuevas() {
        return derivacionRepository.respuestasNoVistas(usuarioActual.obtener()).stream().map(Mapper::derivacion).toList();
    }

    @Transactional
    public int marcarVistas() {
        List<Derivacion> nuevas = derivacionRepository.respuestasNoVistas(usuarioActual.obtener());
        nuevas.forEach(d -> d.setVistoSolicitante(true));
        derivacionRepository.saveAll(nuevas);
        return nuevas.size();
    }
}
