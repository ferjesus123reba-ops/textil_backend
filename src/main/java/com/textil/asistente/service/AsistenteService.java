package com.textil.asistente.service;

import com.textil.asistente.dto.*;
import com.textil.asistente.mapper.Mapper;
import com.textil.asistente.model.*;
import com.textil.asistente.nlp.BuscadorTfIdf;
import com.textil.asistente.nlp.ClasificadorIntencion;
import com.textil.asistente.nlp.ClasificadorIntencion.Intencion;
import com.textil.asistente.nlp.Normalizador;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Orquesta el algoritmo del asistente. Nunca genera texto libre: responde con un registro
 * de la base de conocimiento que supere el umbral, o reconoce que no sabe y deriva (RN02).
 */
@Service
@RequiredArgsConstructor
public class AsistenteService {

    private final UsuarioActualService usuarioActual;
    private final ConocimientoService conocimiento;
    private final PedidoService pedidoService;
    private final DerivacionService derivacionService;
    private final AuditoriaService auditoria;
    private final BurbujaService burbujaService;
    private final ClasificadorIntencion clasificador = new ClasificadorIntencion();

    @Value("${app.asistente.umbral:0.5}")
    private double umbral;

    @Transactional
    public RespuestaAsistenteDTO responder(String texto) {
        Usuario u = usuarioActual.obtener();
        String consultaTexto = texto.trim();
        Intencion intencion = clasificador.clasificar(consultaTexto);
        return switch (intencion) {
            case SALUDO -> saludo(u, consultaTexto);
            case CRITICA -> critica(u, consultaTexto);
            case PEDIDO -> pedido(u, consultaTexto);
            case PEDIDO_CODIGO_INVALIDO -> aclaracion(u, consultaTexto, "PEDIDO",
                    "El código de pedido no tiene un formato válido. Escríbelo así: PED-2026-0003.");
            case PEDIDO_SIN_CODIGO -> aclaracion(u, consultaTexto, "PEDIDO",
                    "Para darte el avance necesito el código del pedido, por ejemplo: \"avance del PED-2026-0003\".");
            case INCIDENCIA -> incidencia(u, consultaTexto);
            case PROCEDIMIENTO -> procedimiento(u, consultaTexto);
        };
    }

    // ---------------------------------------------------------------- RF01
    private RespuestaAsistenteDTO procedimiento(Usuario u, String texto) {
        Normalizador n = conocimiento.normalizador();
        List<Procedimiento> visibles = conocimiento.procedimientosVisibles(u);
        var resultados = conocimiento.buscadorProcedimientos(visibles, n).buscar(n.terminos(texto));

        // Las tarjetas del tablero visibles para el usuario tambien son conocimiento consultable
        var tarjetas = conocimiento.buscadorTarjetas(burbujaService.visiblesPara(u), n).buscar(n.terminos(texto));
        double mejorProc = resultados.isEmpty() ? 0 : resultados.get(0).puntaje();
        double mejorTarjeta = tarjetas.isEmpty() ? 0 : tarjetas.get(0).puntaje();

        // Respuestas que un responsable ya dio a una consulta derivada parecida (si autorizo compartirla)
        var respuestas = conocimiento.buscadorRespuestas(n).buscar(n.terminos(texto));
        if (!respuestas.isEmpty() && respuestas.get(0).puntaje() >= umbral
                && respuestas.get(0).puntaje() > Math.max(mejorProc, mejorTarjeta)) {
            return respuestaResponsable(u, texto, respuestas.get(0).item(), respuestas.get(0).puntaje());
        }
        if (!tarjetas.isEmpty() && tarjetas.get(0).puntaje() >= umbral && tarjetas.get(0).puntaje() > mejorProc) {
            return tarjeta(u, texto, tarjetas.get(0).item(), tarjetas.get(0).puntaje());
        }
        if (resultados.isEmpty() || resultados.get(0).puntaje() < umbral) {
            // Si hubo un candidato cercano se deriva al supervisor de ese proceso; si no, al del area del usuario
            String proceso = (!resultados.isEmpty() && resultados.get(0).puntaje() >= umbral / 2)
                    ? resultados.get(0).item().getProceso() : u.getArea();
            Double p = resultados.isEmpty() ? 0.0 : resultados.get(0).puntaje();
            return sinRespuesta(u, texto, "PROCEDIMIENTO", p, supervisorDe(proceso),
                    "No hay un procedimiento registrado que responda la consulta con suficiente certeza");
        }
        var mejor = resultados.get(0);
        Procedimiento proc = mejor.item();
        List<OpcionDTO> alternativas = resultados.stream().skip(1)
                .filter(r -> r.puntaje() >= umbral && mejor.puntaje() - r.puntaje() <= 0.15)
                .limit(2).map(r -> new OpcionDTO(r.item().getCodigo(), r.item().getTitulo(), r.puntaje())).toList();

        Consulta c = registrar(u, texto, "PROCEDIMIENTO", "RESPONDIDA", "PROCEDIMIENTO", proc.getCodigo(),
                mejor.puntaje(), proc.getFuente());
        return new RespuestaAsistenteDTO(c.getId(), "PROCEDIMIENTO",
                "Encontré el procedimiento " + proc.getCodigo() + ": " + proc.getTitulo() + ".",
                Mapper.fuente(proc.getFuente()), mejor.puntaje(), Mapper.procedimiento(proc), null, null, null,
                alternativas, null);
    }

    private RespuestaAsistenteDTO tarjeta(Usuario u, String texto, Burbuja b, double puntaje) {
        FuenteDTO fuente = Mapper.fuenteTarjeta(b);
        Consulta c = registrar(u, texto, "PROCEDIMIENTO", "RESPONDIDA", "TARJETA", String.valueOf(b.getId()), puntaje, null);
        c.setFuenteTexto(fuente.nombre() + " v" + fuente.version() + " (" + fuente.fechaVigencia() + ")");
        auditoria.registrar(c);
        return new RespuestaAsistenteDTO(c.getId(), "TARJETA",
                "Encontré la tarjeta \"" + b.getTitulo() + "\" del tablero de " + b.getAutor().getNombreCompleto() + ".",
                fuente, puntaje, null, null, null, null, List.of(), Mapper.burbuja(b));
    }

    private RespuestaAsistenteDTO respuestaResponsable(Usuario u, String texto, Derivacion d, double puntaje) {
        FuenteDTO fuente = Mapper.fuenteDerivacion(d);
        Consulta c = registrar(u, texto, "PROCEDIMIENTO", "RESPONDIDA", "DERIVACION", String.valueOf(d.getId()), puntaje, null);
        c.setFuenteTexto(fuente.nombre() + " (" + fuente.fechaVigencia() + ")");
        auditoria.registrar(c);
        return new RespuestaAsistenteDTO(c.getId(), "RESPUESTA_RESPONSABLE",
                d.getAtendidoPor().getNombreCompleto() + " ya respondió una consulta similar: " + d.getComentario(),
                fuente, puntaje, null, null, null, Mapper.derivacion(d), List.of(), null);
    }

    // ---------------------------------------------------------------- RF02
    private RespuestaAsistenteDTO pedido(Usuario u, String texto) {
        String codigo = clasificador.extraerCodigoPedido(texto).orElseThrow();
        Optional<Pedido> opt = pedidoService.buscar(codigo);
        if (opt.isEmpty()) {
            Consulta c = registrar(u, texto, "PEDIDO", "SIN_RESPUESTA", "PEDIDO", codigo, 0.0, null);
            return new RespuestaAsistenteDTO(c.getId(), "SIN_RESPUESTA",
                    "No encontré el pedido " + codigo + " en el sistema de producción. Revisa el código; "
                            + "si es correcto, consulta a Planeamiento.",
                    null, 0.0, null, null, null, null, List.of(), null);
        }
        Pedido p = opt.get();
        Consulta c = registrar(u, texto, "PEDIDO", "RESPONDIDA", "PEDIDO", codigo, 1.0, p.getFuente());
        String msg = "El pedido " + codigo + " está " + estadoLegible(p.getEstado()) + ", en la etapa de "
                + p.getEtapaActual() + " (" + p.getUbicacion() + "), con un avance del " + p.getAvancePct() + "%.";
        return new RespuestaAsistenteDTO(c.getId(), "PEDIDO", msg, Mapper.fuente(p.getFuente()), 1.0, null,
                Mapper.pedido(p, UsuarioActualService.veDatosComerciales(u)), null, null, List.of(), null);
    }

    // ---------------------------------------------------------------- RF03
    private RespuestaAsistenteDTO incidencia(Usuario u, String texto) {
        Normalizador n = conocimiento.normalizador();
        var resultados = conocimiento.buscadorMatriz(n).buscar(n.terminos(texto));
        if (resultados.isEmpty() || resultados.get(0).puntaje() < umbral) {
            Double p = resultados.isEmpty() ? 0.0 : resultados.get(0).puntaje();
            return sinRespuesta(u, texto, "INCIDENCIA", p, supervisorDe(u.getArea()),
                    "La incidencia no figura en la matriz de responsabilidades");
        }
        var mejor = resultados.get(0);
        MatrizResponsabilidad m = mejor.item();
        Consulta c = registrar(u, texto, "INCIDENCIA", "RESPONDIDA", "MATRIZ", String.valueOf(m.getId()),
                mejor.puntaje(), m.getFuente());
        String msg = "Para \"" + m.getTipoIncidencia() + "\" el responsable es " + m.getRolResponsable()
                + ". Si no responde, escala a " + m.getRolEscalamiento() + ".";
        return new RespuestaAsistenteDTO(c.getId(), "RESPONSABLE", msg, Mapper.fuente(m.getFuente()),
                mejor.puntaje(), null, null, Mapper.responsable(m), null, List.of(), null);
    }

    // ---------------------------------------------------------------- RN03
    private RespuestaAsistenteDTO critica(Usuario u, String texto) {
        String limpio = Normalizador.limpiar(texto);
        String destino = limpio.matches(".*\\b(pedido|ped|prioridad|prioriza\\w*|reprogram\\w*|despach\\w*|cancel\\w*|anul\\w*)\\b.*")
                ? "Jefe de Planeamiento" : supervisorDe(u.getArea());
        Consulta c = registrar(u, texto, "CRITICA", "CRITICA", null, null, null, null);
        Derivacion d = derivacionService.crear(c, destino,
                "Decisión operativa crítica: requiere aprobación humana (RN03)", true);
        return new RespuestaAsistenteDTO(c.getId(), "CRITICA",
                "Esta es una decisión operativa crítica y no puedo ejecutarla. La derivé a " + destino
                        + " para que la evalúe y decida.",
                null, null, null, null, null, Mapper.derivacion(d), List.of(), null);
    }

    // ---------------------------------------------------------------- RF05 / RN02
    private RespuestaAsistenteDTO sinRespuesta(Usuario u, String texto, String intencion, Double puntaje,
                                                String destino, String motivo) {
        Consulta c = registrar(u, texto, intencion, "DERIVADA", null, null, puntaje, null);
        Derivacion d = derivacionService.crear(c, destino, motivo, false);
        return new RespuestaAsistenteDTO(c.getId(), "SIN_RESPUESTA",
                "No tengo información registrada para responder esto con seguridad, así que no voy a adivinar. "
                        + "Derivé tu consulta a " + destino + ", que te responderá.",
                null, puntaje, null, null, null, Mapper.derivacion(d), List.of(), null);
    }

    private RespuestaAsistenteDTO aclaracion(Usuario u, String texto, String intencion, String mensaje) {
        Consulta c = registrar(u, texto, intencion, "ACLARACION", null, null, null, null);
        return new RespuestaAsistenteDTO(c.getId(), "ACLARACION", mensaje, null, null, null, null, null, null, List.of(), null);
    }

    private RespuestaAsistenteDTO saludo(Usuario u, String texto) {
        Consulta c = registrar(u, texto, "SALUDO", "RESPONDIDA", null, null, null, null);
        return new RespuestaAsistenteDTO(c.getId(), "SALUDO",
                "Hola " + u.getNombres() + ". Puedo ayudarte con procedimientos operativos, el avance de un pedido "
                        + "(por ejemplo PED-2026-0003) o el responsable ante una incidencia.",
                null, null, null, null, null, null, List.of(), null);
    }

    // ---------------------------------------------------------------- utilitarios
    private Consulta registrar(Usuario u, String texto, String intencion, String resultado, String registroTipo,
                               String registroId, Double puntaje, Fuente fuente) {
        return auditoria.registrar(Consulta.builder().usuario(u).texto(texto).intencion(intencion)
                .resultado(resultado).registroTipo(registroTipo).registroId(registroId).puntaje(puntaje)
                .fuenteTexto(Mapper.fuenteTexto(fuente)).build());
    }

    private static String supervisorDe(String area) {
        if (area == null || area.isBlank() || area.equalsIgnoreCase("Gerencia") || area.equalsIgnoreCase("Planeamiento")) {
            return "Supervisor de turno";
        }
        return "Supervisor de " + area;
    }

    private static String estadoLegible(String estado) {
        return switch (estado) {
            case "EN_PROCESO" -> "en proceso";
            case "RETRASADO" -> "retrasado";
            case "TERMINADO" -> "terminado";
            case "PENDIENTE" -> "pendiente de inicio";
            default -> estado.toLowerCase();
        };
    }

    double getUmbral() {
        return umbral;
    }
}
