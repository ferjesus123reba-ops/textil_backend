package com.textil.asistente.mapper;

import com.textil.asistente.dto.*;
import com.textil.asistente.model.*;

import java.util.Arrays;

/** Conversion manual entidad -> DTO (mismo enfoque que MapperManual de sis-lab). */
public final class Mapper {
    private Mapper() {}

    public static UsuarioDTO usuario(Usuario u) {
        return new UsuarioDTO(u.getId(), u.getUsername(), u.getNombreCompleto(), u.getApodo(), u.getArea(),
                u.getRol().getCodigo(), u.getRol().getNombre(), u.getRol().getNivel());
    }

    public static FuenteDTO fuente(Fuente f) {
        return f == null ? null : new FuenteDTO(f.getNombre(), f.getTipo(), f.getVersion(), f.getFechaVigencia());
    }

    public static String fuenteTexto(Fuente f) {
        return f == null ? null : f.getNombre() + " v" + f.getVersion() + " (" + f.getFechaVigencia() + ")";
    }

    public static ProcedimientoDTO procedimiento(Procedimiento p) {
        return new ProcedimientoDTO(p.getId(), p.getCodigo(), p.getTitulo(), p.getProceso(), p.getResumen(),
                Arrays.stream(p.getPasos().split("\n")).map(String::trim).filter(s -> !s.isEmpty()).toList(),
                fuente(p.getFuente()));
    }

    public static PedidoDTO pedido(Pedido p, boolean verComercial) {
        return new PedidoDTO(p.getCodigo(), verComercial ? p.getCliente() : null, p.getProducto(), p.getCantidad(),
                verComercial ? p.getMontoUsd() : null, p.getFechaEntrega(), p.getEstado(), p.getEtapaActual(),
                p.getUbicacion(), p.getAvancePct(), p.getActualizadoEn(),
                p.getEtapas().stream().map(e -> new EtapaDTO(e.getEtapa(), e.getOrden(), e.getEstado(),
                        e.getAvancePct(), e.getInicio(), e.getFin())).toList(),
                fuente(p.getFuente()), !verComercial);
    }

    public static ResponsableDTO responsable(MatrizResponsabilidad m) {
        return new ResponsableDTO(m.getTipoIncidencia(), m.getProceso(), m.getCriticidad(), m.getRolResponsable(),
                m.getRolEscalamiento(), m.getContacto(), m.getAccionInmediata(), fuente(m.getFuente()));
    }

    public static DerivacionDTO derivacion(Derivacion d) {
        Usuario u = d.getConsulta().getUsuario();
        return new DerivacionDTO(d.getId(), d.getConsulta().getId(), d.getConsulta().getTexto(), u.getNombreCompleto(),
                u.getArea(), d.getRolDestino(), d.getMotivo(), Boolean.TRUE.equals(d.getCritica()), d.getEstado(),
                d.getAtendidoPor() == null ? null : d.getAtendidoPor().getNombreCompleto(), d.getComentario(),
                d.getCreadoEn(), d.getAtendidoEn(), Boolean.TRUE.equals(d.getVistoSolicitante()),
                Boolean.TRUE.equals(d.getCompartida()));
    }

    /** RF04: la respuesta de un responsable tambien se cita con autor, numero de caso y fecha. */
    public static FuenteDTO fuenteDerivacion(Derivacion d) {
        return new FuenteDTO("Respuesta de " + d.getAtendidoPor().getNombreCompleto() + " (" + d.getRolDestino()
                + ") al caso #" + d.getId(), "DERIVACION", "1", d.getAtendidoEn().toLocalDate());
    }

    public static BurbujaDTO burbuja(Burbuja b) {
        return new BurbujaDTO(b.getId(), b.getAutor().getId(), b.getAutor().getNombreCompleto(), b.getTitulo(),
                b.getDescripcion(), b.getColor(), b.getPosX(), b.getPosY(), b.getFechaEntrega(), b.getCreadoEn(),
                b.getActualizadoEn(), b.getVersion(), new java.util.ArrayList<>(b.getEtiquetas()),
                b.getAdjuntos().stream().map(a -> new AdjuntoDTO(a.getId(), a.getNombre(), a.getTipo(),
                        a.getContentType(), a.getTamano(), a.getUrl())).toList());
    }

    /** Una tarjeta citada como fuente: nombre, version y fecha de su ultima edicion (RF04). */
    public static FuenteDTO fuenteTarjeta(Burbuja b) {
        return new FuenteDTO("Tarjeta \"" + b.getTitulo() + "\" de " + b.getAutor().getNombreCompleto(), "TARJETA",
                String.valueOf(b.getVersion()), b.getActualizadoEn().toLocalDate());
    }

    public static ConexionDTO conexion(BurbujaConexion c) {
        return new ConexionDTO(c.getId(), c.getOrigen().getId(), c.getDestino().getId());
    }

    public static RolDTO rol(Rol r) {
        return new RolDTO(r.getId(), r.getCodigo(), r.getNombre(), r.getNivel());
    }

    public static ConsultaDTO consulta(Consulta c) {
        String registro = c.getRegistroTipo() == null ? null : c.getRegistroTipo() + " " + c.getRegistroId();
        return new ConsultaDTO(c.getId(), c.getUsuario().getNombreCompleto(), c.getUsuario().getRol().getNombre(),
                c.getTexto(), c.getIntencion(), c.getResultado(), registro, c.getPuntaje(), c.getFuenteTexto(),
                c.getCreadoEn(), c.getValoracion());
    }
}
