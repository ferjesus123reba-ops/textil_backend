package com.textil.asistente.service;

import com.textil.asistente.dto.MensajeDTO;
import com.textil.asistente.dto.MensajeFormDTO;
import com.textil.asistente.exception.AccesoDenegadoException;
import com.textil.asistente.exception.ReglaNegocioException;
import com.textil.asistente.exception.ResourceNotFoundException;
import com.textil.asistente.model.Mensaje;
import com.textil.asistente.model.Usuario;
import com.textil.asistente.repository.MensajeRepository;
import com.textil.asistente.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mensajes entre usuarios con menciones. "Hola, ¿a qué hora termina corte? @juan @perez"
 * abre un hilo que solo ven y responden el autor y los mencionados.
 */
@Service
@RequiredArgsConstructor
public class MensajeService {

    private static final Pattern MENCION = Pattern.compile("@([A-Za-z0-9_.]{3,20})");

    private final MensajeRepository mensajeRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioActualService usuarioActual;

    /** Extrae @apodos validos; si alguno no existe, avisa cual. */
    public Set<Usuario> menciones(String texto) {
        Set<Usuario> out = new LinkedHashSet<>();
        List<String> invalidos = new ArrayList<>();
        Matcher m = MENCION.matcher(texto);
        while (m.find()) {
            String apodo = m.group(1).replaceAll("[.]+$", "");
            usuarioRepository.findByApodoIgnoreCase(apodo).filter(u -> Boolean.TRUE.equals(u.getActivo()))
                    .ifPresentOrElse(out::add, () -> invalidos.add("@" + apodo));
        }
        if (!invalidos.isEmpty()) {
            throw new ReglaNegocioException("No existe ningun usuario con " + String.join(", ", invalidos));
        }
        return out;
    }

    public static boolean participa(Mensaje hilo, Usuario u) {
        return hilo.getAutor().getId().equals(u.getId())
                || hilo.getMencionados().stream().anyMatch(x -> x.getId().equals(u.getId()));
    }

    @Transactional(readOnly = true)
    public List<MensajeDTO> misHilos() {
        Usuario yo = usuarioActual.obtener();
        return mensajeRepository.hilosDe(yo).stream().map(this::dtoHilo).toList();
    }

    @Transactional
    public MensajeDTO enviar(MensajeFormDTO dto) {
        Usuario yo = usuarioActual.obtener();
        String texto = dto.texto().trim();
        if (dto.hiloId() == null) {
            Set<Usuario> mencionados = menciones(texto);
            mencionados.removeIf(u -> u.getId().equals(yo.getId()));
            if (mencionados.isEmpty()) {
                throw new ReglaNegocioException("Menciona al menos a un companero con @apodo para iniciar la conversacion");
            }
            Mensaje m = mensajeRepository.save(Mensaje.builder().autor(yo).texto(texto).mencionados(mencionados).build());
            return dtoHilo(m);
        }
        Mensaje hilo = mensajeRepository.findById(dto.hiloId())
                .orElseThrow(() -> new ResourceNotFoundException("Conversacion no encontrada"));
        if (hilo.getHilo() != null) hilo = hilo.getHilo();
        if (!participa(hilo, yo)) throw new AccesoDenegadoException("Solo los involucrados pueden responder este mensaje");
        // En una respuesta se puede sumar a alguien mas mencionandolo
        Set<Usuario> nuevos = menciones(texto);
        nuevos.removeIf(u -> u.getId().equals(yo.getId()));
        hilo.getMencionados().addAll(nuevos);
        mensajeRepository.save(Mensaje.builder().autor(yo).texto(texto).hilo(hilo).build());
        return dtoHilo(mensajeRepository.save(hilo));
    }

    private MensajeDTO dtoHilo(Mensaje h) {
        List<String> involucrados = new ArrayList<>();
        involucrados.add(h.getAutor().getApodo());
        h.getMencionados().forEach(u -> involucrados.add(u.getApodo()));
        List<MensajeDTO> respuestas = mensajeRepository.findByHiloOrderByCreadoEnAsc(h).stream().map(r ->
                new MensajeDTO(r.getId(), r.getAutor().getId(), r.getAutor().getNombreCompleto(), r.getAutor().getApodo(),
                        r.getTexto(), r.getCreadoEn(), List.of(), List.of())).toList();
        return new MensajeDTO(h.getId(), h.getAutor().getId(), h.getAutor().getNombreCompleto(), h.getAutor().getApodo(),
                h.getTexto(), h.getCreadoEn(), involucrados, respuestas);
    }
}
