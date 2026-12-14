package com.textil.asistente.service;

import com.textil.asistente.dto.*;
import com.textil.asistente.exception.AccesoDenegadoException;
import com.textil.asistente.exception.ReglaNegocioException;
import com.textil.asistente.exception.ResourceNotFoundException;
import com.textil.asistente.mapper.Mapper;
import com.textil.asistente.model.*;
import com.textil.asistente.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Tablero de burbujas. Reglas:
 *  - solo el dueno crea, edita, mueve, conecta o borra sus burbujas;
 *  - un usuario ve su tablero y los de niveles inferiores de la piramide (RNF02).
 */
@Service
@RequiredArgsConstructor
public class BurbujaService {

    private static final String[] COLORES = {"#24407a", "#c2410c", "#13875b", "#7c3aed", "#b7791f", "#0e7490"};

    private final BurbujaRepository burbujaRepository;
    private final BurbujaConexionRepository conexionRepository;
    private final AdjuntoRepository adjuntoRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioActualService usuarioActual;
    private final ArchivoService archivos;

    public static boolean puedeVer(Usuario quien, Usuario dueno) {
        return quien.getId().equals(dueno.getId()) || dueno.getRol().getNivel() > quien.getRol().getNivel();
    }

    /** Lista de tableros que el usuario puede abrir (el suyo primero). */
    @Transactional(readOnly = true)
    public List<UsuarioPiramideDTO> tablerosVisibles() {
        Usuario yo = usuarioActual.obtener();
        Map<Long, Long> conteo = new HashMap<>();
        burbujaRepository.findAll().forEach(b -> conteo.merge(b.getAutor().getId(), 1L, Long::sum));
        return usuarioRepository.findAllByOrderByIdAsc().stream()
                .filter(u -> Boolean.TRUE.equals(u.getActivo()) && puedeVer(yo, u))
                .sorted(Comparator.comparing((Usuario u) -> !u.getId().equals(yo.getId())).thenComparing(u -> u.getRol().getNivel()))
                .map(u -> new UsuarioPiramideDTO(u.getId(), u.getNombreCompleto(), u.getApodo(), u.getArea(),
                        u.getRol().getNombre(), u.getRol().getNivel(), true, conteo.getOrDefault(u.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public TableroDTO tablero(Long usuarioId) {
        Usuario yo = usuarioActual.obtener();
        Usuario dueno = usuarioId == null ? yo : usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        if (!puedeVer(yo, dueno)) {
            throw new AccesoDenegadoException("Solo puedes ver los diagramas de niveles inferiores al tuyo");
        }
        return new TableroDTO(dueno.getId(), dueno.getNombreCompleto(), dueno.getRol().getNombre(), dueno.getRol().getNivel(),
                dueno.getId().equals(yo.getId()),
                burbujaRepository.findByAutorOrderByIdAsc(dueno).stream().map(Mapper::burbuja).toList(),
                conexionRepository.findByOrigenAutor(dueno).stream().map(Mapper::conexion).toList());
    }

    @Transactional
    public BurbujaDTO crear(BurbujaFormDTO dto) {
        Usuario yo = usuarioActual.obtener();
        int n = burbujaRepository.findByAutorOrderByIdAsc(yo).size();
        Burbuja b = Burbuja.builder().autor(yo)
                .color(dto.color() != null ? dto.color() : COLORES[n % COLORES.length])
                .posX(dto.posX() != null ? dto.posX() : 120 + (n % 5) * 170)
                .posY(dto.posY() != null ? dto.posY() : 110 + (n / 5) * 170).build();
        aplicar(b, dto);
        return Mapper.burbuja(burbujaRepository.save(b));
    }

    @Transactional
    public BurbujaDTO editar(Long id, BurbujaFormDTO dto) {
        Burbuja b = propia(id);
        aplicar(b, dto);
        if (dto.color() != null) b.setColor(dto.color());
        if (dto.posX() != null) b.setPosX(dto.posX());
        if (dto.posY() != null) b.setPosY(dto.posY());
        b.setVersion(b.getVersion() + 1);
        b.setActualizadoEn(LocalDateTime.now());
        return Mapper.burbuja(burbujaRepository.save(b));
    }

    @Transactional
    public BurbujaDTO mover(Long id, PosicionDTO dto) {
        Burbuja b = propia(id);
        b.setPosX(dto.posX());
        b.setPosY(dto.posY());
        return Mapper.burbuja(burbujaRepository.save(b));
    }

    @Transactional
    public void eliminar(Long id) {
        Burbuja b = propia(id);
        conexionRepository.eliminarDe(b);
        b.getAdjuntos().forEach(archivos::borrar);
        burbujaRepository.delete(b);
    }

    @Transactional
    public ConexionDTO conectar(ConexionFormDTO dto) {
        if (dto.origenId().equals(dto.destinoId())) throw new ReglaNegocioException("Una burbuja no puede conectarse consigo misma");
        Burbuja o = propia(dto.origenId());
        Burbuja d = propia(dto.destinoId());
        if (conexionRepository.existsByOrigenAndDestino(o, d) || conexionRepository.existsByOrigenAndDestino(d, o)) {
            throw new ReglaNegocioException("Esas burbujas ya estan conectadas");
        }
        return Mapper.conexion(conexionRepository.save(BurbujaConexion.builder().origen(o).destino(d).build()));
    }

    @Transactional
    public void desconectar(Long conexionId) {
        BurbujaConexion c = conexionRepository.findById(conexionId)
                .orElseThrow(() -> new ResourceNotFoundException("Conexion no encontrada"));
        propia(c.getOrigen().getId());
        conexionRepository.delete(c);
    }

    @Transactional
    public BurbujaDTO adjuntar(Long id, MultipartFile archivo) {
        Burbuja b = propia(id);
        if (b.getAdjuntos().size() >= 6) throw new ReglaNegocioException("Una tarjeta admite hasta 6 archivos");
        ArchivoService.Guardado g = archivos.guardar(archivo);
        String nombre = archivo.getOriginalFilename() == null ? g.archivo() : archivo.getOriginalFilename();
        b.getAdjuntos().add(Adjunto.builder().burbuja(b).nombre(nombre.length() > 150 ? nombre.substring(0, 150) : nombre)
                .tipo(g.tipo()).contentType(g.contentType()).archivo(g.archivo()).url(g.url()).tamano(g.tamano()).build());
        b.setVersion(b.getVersion() + 1);
        b.setActualizadoEn(LocalDateTime.now());
        return Mapper.burbuja(burbujaRepository.save(b));
    }

    @Transactional
    public BurbujaDTO quitarAdjunto(Long adjuntoId) {
        Adjunto a = adjuntoRepository.findById(adjuntoId).orElseThrow(() -> new ResourceNotFoundException("Archivo no encontrado"));
        Burbuja b = propia(a.getBurbuja().getId());
        b.getAdjuntos().remove(a);
        archivos.borrar(a);
        b.setVersion(b.getVersion() + 1);
        b.setActualizadoEn(LocalDateTime.now());
        return Mapper.burbuja(burbujaRepository.save(b));
    }

    /** Para descargar un adjunto hay que poder ver el tablero de su dueno. */
    @Transactional(readOnly = true)
    public Adjunto adjuntoVisible(Long adjuntoId) {
        Adjunto a = adjuntoRepository.findById(adjuntoId).orElseThrow(() -> new ResourceNotFoundException("Archivo no encontrado"));
        if (!puedeVer(usuarioActual.obtener(), a.getBurbuja().getAutor())) throw new AccesoDenegadoException("No puedes ver este archivo");
        return a;
    }

    /** Burbujas que el asistente puede consultar para este usuario. */
    @Transactional(readOnly = true)
    public List<Burbuja> visiblesPara(Usuario u) {
        return burbujaRepository.visiblesPara(u, u.getRol().getNivel());
    }

    private Burbuja propia(Long id) {
        Burbuja b = burbujaRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Burbuja no encontrada"));
        if (!b.getAutor().getId().equals(usuarioActual.obtener().getId())) {
            throw new AccesoDenegadoException("Solo el dueno puede modificar esta burbuja");
        }
        return b;
    }

    private void aplicar(Burbuja b, BurbujaFormDTO dto) {
        b.setTitulo(dto.titulo().trim());
        b.setDescripcion(dto.descripcion() == null ? null : dto.descripcion().trim());
        b.setFechaEntrega(dto.fechaEntrega());
        if (dto.fechaEntrega() != null && b.getCreadoEn() != null && dto.fechaEntrega().isBefore(b.getCreadoEn().toLocalDate())) {
            throw new ReglaNegocioException("La fecha de entrega no puede ser anterior a la fecha de creacion");
        }
        if (dto.fechaEntrega() != null && b.getCreadoEn() == null && dto.fechaEntrega().isBefore(java.time.LocalDate.now())) {
            throw new ReglaNegocioException("La fecha de entrega no puede ser anterior a hoy");
        }
        Set<String> etiquetas = new LinkedHashSet<>();
        if (dto.etiquetas() != null) {
            for (String e : dto.etiquetas()) {
                if (e != null && !e.isBlank()) etiquetas.add(e.trim().toLowerCase(Locale.ROOT));
            }
        }
        b.getEtiquetas().clear();
        b.getEtiquetas().addAll(etiquetas);
    }
}
