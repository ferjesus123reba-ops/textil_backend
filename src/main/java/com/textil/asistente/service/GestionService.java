package com.textil.asistente.service;

import com.textil.asistente.dto.ConsultaDTO;
import com.textil.asistente.dto.PedidoDTO;
import com.textil.asistente.dto.gestion.*;
import com.textil.asistente.exception.AccesoDenegadoException;
import com.textil.asistente.exception.ReglaNegocioException;
import com.textil.asistente.exception.ResourceNotFoundException;
import com.textil.asistente.mapper.Mapper;
import com.textil.asistente.model.*;
import com.textil.asistente.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Gestion de la base de conocimiento (procedimientos con version, pedidos con etapas, matriz de responsables)
 * y panel de planeamiento. Solo Supervisor o superior (nivel 3 o menor). Cada cambio crea una fuente nueva:
 * el asistente siempre cita la version vigente (RF04) y queda quien y cuando la cambio (RN01).
 */
@Service
@RequiredArgsConstructor
public class GestionService {

    public static final String[] ETAPAS = {"Tejeduría", "Tintorería", "Corte", "Costura", "Acabados", "Empaque"};
    private static final DateTimeFormatter VERSION_SISTEMA = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");

    private final ProcedimientoRepository procedimientoRepository;
    private final PedidoRepository pedidoRepository;
    private final MatrizResponsabilidadRepository matrizRepository;
    private final FuenteRepository fuenteRepository;
    private final ConsultaRepository consultaRepository;
    private final DerivacionRepository derivacionRepository;
    private final UsuarioActualService usuarioActual;

    private Usuario gestor() {
        return usuarioActual.exigirNivel(UsuarioActualService.NIVEL_SUPERVISOR);
    }

    // ------------------------------------------------------------------ procedimientos

    @Transactional(readOnly = true)
    public List<ProcedimientoGestionDTO> procedimientos() {
        Usuario u = gestor();
        return procedimientoRepository.findByNivelAccesoGreaterThanEqualOrderByCodigo(u.getRol().getNivel())
                .stream().map(GestionService::procedimiento).toList();
    }

    @Transactional
    public ProcedimientoGestionDTO crearProcedimiento(ProcedimientoFormDTO f) {
        Usuario u = gestor();
        validarNivelAcceso(u, f.nivelAcceso());
        String codigo = f.codigo().trim().toUpperCase(Locale.ROOT);
        if (procedimientoRepository.existsByCodigo(codigo)) throw new ReglaNegocioException("Ya existe el procedimiento " + codigo);
        Fuente fuente = fuenteRepository.save(Fuente.builder().nombre(nombreInstructivo(codigo, f.titulo()))
                .tipo("INSTRUCTIVO").version("1.0").fechaVigencia(f.fechaVigencia()).build());
        Procedimiento p = Procedimiento.builder().codigo(codigo).fuente(fuente).build();
        copiar(f, p);
        return procedimiento(procedimientoRepository.save(p));
    }

    /** Editar publica una version nueva: 2.1 pasa a 2.2 y la fecha de vigencia no puede retroceder. */
    @Transactional
    public ProcedimientoGestionDTO editarProcedimiento(Long id, ProcedimientoFormDTO f) {
        Usuario u = gestor();
        Procedimiento p = procedimientoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Procedimiento no encontrado"));
        validarNivelAcceso(u, p.getNivelAcceso());
        validarNivelAcceso(u, f.nivelAcceso());
        String codigo = f.codigo().trim().toUpperCase(Locale.ROOT);
        if (!codigo.equals(p.getCodigo())) throw new ReglaNegocioException("El codigo de un procedimiento no se puede cambiar");
        if (f.fechaVigencia().isBefore(p.getFuente().getFechaVigencia())) {
            throw new ReglaNegocioException("La fecha de vigencia no puede ser anterior a la de la version actual ("
                    + p.getFuente().getFechaVigencia() + ")");
        }
        Fuente nueva = fuenteRepository.save(Fuente.builder().nombre(nombreInstructivo(codigo, f.titulo()))
                .tipo("INSTRUCTIVO").version(siguienteVersion(p.getFuente().getVersion()))
                .fechaVigencia(f.fechaVigencia()).build());
        copiar(f, p);
        p.setFuente(nueva);
        return procedimiento(procedimientoRepository.save(p));
    }

    @Transactional
    public void eliminarProcedimiento(Long id) {
        Usuario u = gestor();
        Procedimiento p = procedimientoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Procedimiento no encontrado"));
        validarNivelAcceso(u, p.getNivelAcceso());
        procedimientoRepository.delete(p);
    }

    private static void validarNivelAcceso(Usuario u, int nivelAcceso) {
        if (nivelAcceso < u.getRol().getNivel()) {
            throw new AccesoDenegadoException("No puedes gestionar procedimientos restringidos a un nivel superior al tuyo");
        }
    }

    private static void copiar(ProcedimientoFormDTO f, Procedimiento p) {
        p.setTitulo(f.titulo().trim());
        p.setProceso(f.proceso().trim());
        p.setResumen(f.resumen().trim());
        p.setPasos(Arrays.stream(f.pasos().split("\\R")).map(String::trim).filter(s -> !s.isEmpty())
                .collect(Collectors.joining("\n")));
        p.setPalabrasClave(f.palabrasClave().trim());
        p.setNivelAcceso(f.nivelAcceso());
    }

    private static String nombreInstructivo(String codigo, String titulo) {
        String n = "Instructivo " + codigo + " - " + titulo.trim();
        return n.length() > 120 ? n.substring(0, 120) : n;
    }

    static String siguienteVersion(String actual) {
        try {
            String[] p = actual.split("\\.");
            if (p.length == 2) return Integer.parseInt(p[0]) + "." + (Integer.parseInt(p[1]) + 1);
            if (p.length == 1) return Integer.parseInt(p[0]) + ".1";
        } catch (NumberFormatException ignored) { }
        return "1.0";
    }

    static ProcedimientoGestionDTO procedimiento(Procedimiento p) {
        return new ProcedimientoGestionDTO(p.getId(), p.getCodigo(), p.getTitulo(), p.getProceso(), p.getResumen(),
                p.getPasos(), p.getPalabrasClave(), p.getNivelAcceso(), Mapper.fuente(p.getFuente()));
    }

    // ------------------------------------------------------------------ pedidos

    @Transactional
    public PedidoDTO crearPedido(PedidoFormDTO f) {
        Usuario u = gestor();
        String codigo = PedidoService.validarCodigo(f.codigo());
        if (pedidoRepository.existsById(codigo)) throw new ReglaNegocioException("Ya existe el pedido " + codigo);
        if (f.fechaEntrega().isBefore(LocalDate.now())) throw new ReglaNegocioException("La fecha de entrega no puede ser anterior a hoy");
        Pedido p = Pedido.builder().codigo(codigo).build();
        datos(f, p);
        if (p.getUbicacion() == null) p.setUbicacion("Pendiente de inicio");
        for (int i = 0; i < ETAPAS.length; i++) {
            p.getEtapas().add(EtapaPedido.builder().pedido(p).etapa(ETAPAS[i]).orden(i + 1).estado("PENDIENTE").avancePct(0).build());
        }
        recalcular(p, f.retrasado(), u);
        return Mapper.pedido(pedidoRepository.save(p), true);
    }

    @Transactional
    public PedidoDTO editarPedido(String codigo, PedidoFormDTO f) {
        Usuario u = gestor();
        Pedido p = pedido(codigo);
        if (!p.getCodigo().equals(PedidoService.validarCodigo(f.codigo()))) {
            throw new ReglaNegocioException("El codigo de un pedido no se puede cambiar");
        }
        datos(f, p);
        recalcular(p, f.retrasado(), u);
        return Mapper.pedido(pedidoRepository.save(p), true);
    }

    /** Las etapas avanzan en orden: no se puede avanzar una etapa si la anterior no esta completa. */
    @Transactional
    public PedidoDTO avanzarEtapa(String codigo, int orden, EtapaFormDTO f) {
        Usuario u = gestor();
        Pedido p = pedido(codigo);
        List<EtapaPedido> etapas = p.getEtapas();
        if (orden < 1 || orden > etapas.size()) throw new ReglaNegocioException("La etapa " + orden + " no existe");
        EtapaPedido e = etapas.get(orden - 1);
        int av = f.avancePct();
        if (av > 0 && orden > 1 && etapas.get(orden - 2).getAvancePct() < 100) {
            throw new ReglaNegocioException("Primero completa la etapa " + etapas.get(orden - 2).getEtapa());
        }
        if (av < 100 && orden < etapas.size() && etapas.get(orden).getAvancePct() > 0) {
            throw new ReglaNegocioException("No puedes reabrir " + e.getEtapa() + " porque " + etapas.get(orden).getEtapa() + " ya empezó");
        }
        LocalDate hoy = LocalDate.now();
        e.setAvancePct(av);
        e.setEstado(av == 100 ? "COMPLETADA" : av > 0 ? "EN_CURSO" : "PENDIENTE");
        e.setInicio(av > 0 ? (e.getInicio() == null ? hoy : e.getInicio()) : null);
        e.setFin(av == 100 ? (e.getFin() == null ? hoy : e.getFin()) : null);
        if (f.ubicacion() != null && !f.ubicacion().isBlank()) p.setUbicacion(f.ubicacion().trim());
        recalcular(p, "RETRASADO".equals(p.getEstado()) && p.getFechaEntrega().isAfter(hoy.minusDays(1)), u);
        return Mapper.pedido(pedidoRepository.save(p), true);
    }

    @Transactional
    public void eliminarPedido(String codigo) {
        gestor();
        pedidoRepository.delete(pedido(codigo));
    }

    private Pedido pedido(String codigo) {
        String c = PedidoService.validarCodigo(codigo);
        return pedidoRepository.findById(c).orElseThrow(() -> new ResourceNotFoundException("No existe el pedido " + c));
    }

    private static void datos(PedidoFormDTO f, Pedido p) {
        p.setCliente(f.cliente().trim());
        p.setProducto(f.producto().trim());
        p.setCantidad(f.cantidad());
        p.setMontoUsd(f.montoUsd());
        p.setFechaEntrega(f.fechaEntrega());
        if (f.ubicacion() != null && !f.ubicacion().isBlank()) p.setUbicacion(f.ubicacion().trim());
    }

    /** Avance = promedio de etapas; estado y etapa actual se deducen; la fuente registra quien actualizo y cuando. */
    private void recalcular(Pedido p, boolean marcadoRetrasado, Usuario u) {
        List<EtapaPedido> etapas = p.getEtapas();
        int suma = etapas.stream().mapToInt(EtapaPedido::getAvancePct).sum();
        p.setAvancePct(Math.round(suma / (float) etapas.size()));
        Optional<EtapaPedido> actual = etapas.stream().filter(e -> e.getAvancePct() < 100).findFirst();
        boolean terminado = actual.isEmpty();
        boolean sinIniciar = suma == 0;
        p.setEtapaActual(terminado ? "Despacho" : sinIniciar ? "Sin iniciar" : actual.get().getEtapa());
        boolean vencido = !terminado && p.getFechaEntrega().isBefore(LocalDate.now());
        p.setEstado(terminado ? "TERMINADO" : (vencido || marcadoRetrasado) ? "RETRASADO" : sinIniciar ? "PENDIENTE" : "EN_PROCESO");
        LocalDateTime ahora = LocalDateTime.now();
        p.setActualizadoEn(ahora);
        p.setFuente(fuenteRepository.save(Fuente.builder()
                .nombre("Registro de pedidos - actualizado por " + u.getUsername()).tipo("SISTEMA")
                .version(ahora.format(VERSION_SISTEMA)).fechaVigencia(ahora.toLocalDate()).build()));
    }

    // ------------------------------------------------------------------ matriz de responsabilidades

    @Transactional(readOnly = true)
    public List<MatrizDTO> matriz() {
        gestor();
        return matrizRepository.findAllByOrderByProcesoAscTipoIncidenciaAsc().stream().map(GestionService::matriz).toList();
    }

    @Transactional
    public MatrizDTO crearMatriz(MatrizFormDTO f) {
        gestor();
        MatrizResponsabilidad m = new MatrizResponsabilidad();
        copiar(f, m);
        m.setFuente(fuenteMatriz("1.0"));
        return matriz(matrizRepository.save(m));
    }

    @Transactional
    public MatrizDTO editarMatriz(Long id, MatrizFormDTO f) {
        gestor();
        MatrizResponsabilidad m = matrizRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de la matriz no encontrado"));
        copiar(f, m);
        m.setFuente(fuenteMatriz(siguienteVersion(m.getFuente().getVersion())));
        return matriz(matrizRepository.save(m));
    }

    @Transactional
    public void eliminarMatriz(Long id) {
        gestor();
        matrizRepository.delete(matrizRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de la matriz no encontrado")));
    }

    private Fuente fuenteMatriz(String version) {
        return fuenteRepository.save(Fuente.builder().nombre("Matriz de responsabilidades ante incidencias")
                .tipo("MATRIZ").version(version).fechaVigencia(LocalDate.now()).build());
    }

    private static void copiar(MatrizFormDTO f, MatrizResponsabilidad m) {
        m.setTipoIncidencia(f.tipoIncidencia().trim());
        m.setProceso(f.proceso().trim());
        m.setPalabrasClave(f.palabrasClave().trim());
        m.setCriticidad(f.criticidad());
        m.setRolResponsable(f.rolResponsable().trim());
        m.setRolEscalamiento(f.rolEscalamiento().trim());
        m.setContacto(f.contacto().trim());
        m.setAccionInmediata(f.accionInmediata().trim());
    }

    static MatrizDTO matriz(MatrizResponsabilidad m) {
        return new MatrizDTO(m.getId(), m.getTipoIncidencia(), m.getProceso(), m.getPalabrasClave(), m.getCriticidad(),
                m.getRolResponsable(), m.getRolEscalamiento(), m.getContacto(), m.getAccionInmediata(),
                Mapper.fuente(m.getFuente()));
    }

    // ------------------------------------------------------------------ panel de planeamiento

    @Transactional(readOnly = true)
    public DashboardDTO dashboard() {
        gestor();
        LocalDate hoy = LocalDate.now();
        List<Pedido> pedidos = pedidoRepository.findAllByOrderByFechaEntregaAsc();
        Map<String, Long> porEtapa = new LinkedHashMap<>();
        porEtapa.put("Sin iniciar", 0L);
        for (String e : ETAPAS) porEtapa.put(e, 0L);
        porEtapa.put("Despacho", 0L);
        pedidos.forEach(p -> porEtapa.merge(p.getEtapaActual(), 1L, Long::sum));
        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (String e : List.of("PENDIENTE", "EN_PROCESO", "RETRASADO", "TERMINADO")) porEstado.put(e, 0L);
        pedidos.forEach(p -> porEstado.merge(p.getEstado(), 1L, Long::sum));

        List<PedidoDTO> atrasados = pedidos.stream()
                .filter(p -> "RETRASADO".equals(p.getEstado()) || (!"TERMINADO".equals(p.getEstado()) && p.getFechaEntrega().isBefore(hoy)))
                .map(p -> Mapper.pedido(p, true)).toList();
        Set<String> codigosAtrasados = atrasados.stream().map(PedidoDTO::codigo).collect(Collectors.toSet());
        List<PedidoDTO> porVencer = pedidos.stream()
                .filter(p -> !"TERMINADO".equals(p.getEstado()) && !codigosAtrasados.contains(p.getCodigo())
                        && !p.getFechaEntrega().isBefore(hoy) && !p.getFechaEntrega().isAfter(hoy.plusDays(7)))
                .map(p -> Mapper.pedido(p, true)).toList();

        List<Consulta> consultas = consultaRepository.findAll();
        Function<String, Long> contar = r -> consultas.stream().filter(c -> r.equals(c.getResultado())).count();
        Comparator<Consulta> recientes = Comparator.comparing(Consulta::getCreadoEn).reversed();
        List<ConsultaDTO> sinRespuesta = consultas.stream()
                .filter(c -> "DERIVADA".equals(c.getResultado()) || "SIN_RESPUESTA".equals(c.getResultado()))
                .sorted(recientes).limit(5).map(Mapper::consulta).toList();
        List<ConsultaDTO> noUtiles = consultas.stream().filter(c -> Integer.valueOf(-1).equals(c.getValoracion()))
                .sorted(recientes).limit(5).map(Mapper::consulta).toList();
        return new DashboardDTO(pedidos.size(), porEtapa, porEstado, atrasados, porVencer,
                consultas.size(), contar.apply("RESPONDIDA"), contar.apply("DERIVADA") + contar.apply("SIN_RESPUESTA"),
                contar.apply("CRITICA"), derivacionRepository.countByEstado(Derivacion.PENDIENTE),
                consultas.stream().filter(c -> Integer.valueOf(1).equals(c.getValoracion())).count(),
                consultas.stream().filter(c -> Integer.valueOf(-1).equals(c.getValoracion())).count(),
                sinRespuesta, noUtiles);
    }
}
