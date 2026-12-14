package com.textil.asistente.service;

import com.textil.asistente.model.Burbuja;
import com.textil.asistente.model.Derivacion;
import com.textil.asistente.model.MatrizResponsabilidad;
import com.textil.asistente.model.Procedimiento;
import com.textil.asistente.model.Sinonimo;
import com.textil.asistente.model.Usuario;
import com.textil.asistente.nlp.BuscadorTfIdf;
import com.textil.asistente.nlp.Normalizador;
import com.textil.asistente.repository.DerivacionRepository;
import com.textil.asistente.repository.MatrizResponsabilidadRepository;
import com.textil.asistente.repository.ProcedimientoRepository;
import com.textil.asistente.repository.SinonimoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Arma los indices de busqueda sobre la base de conocimiento simulada.
 * El corpus es pequeno, por eso se arma en cada consulta: cualquier cambio en la BD se ve al instante.
 */
@Service
@RequiredArgsConstructor
public class ConocimientoService {

    private final SinonimoRepository sinonimoRepository;
    private final ProcedimientoRepository procedimientoRepository;
    private final MatrizResponsabilidadRepository matrizRepository;
    private final DerivacionRepository derivacionRepository;

    @Transactional(readOnly = true)
    public Normalizador normalizador() {
        Map<String, String> mapa = sinonimoRepository.findAll().stream()
                .collect(Collectors.toMap(Sinonimo::getTermino, Sinonimo::getEquivalente, (a, b) -> a));
        return new Normalizador(mapa);
    }

    /** Solo los procedimientos que el nivel del usuario puede ver (RNF02). */
    @Transactional(readOnly = true)
    public List<Procedimiento> procedimientosVisibles(Usuario u) {
        return procedimientoRepository.findByNivelAccesoGreaterThanEqualOrderByCodigo(u.getRol().getNivel());
    }

    public BuscadorTfIdf<Procedimiento> buscadorProcedimientos(List<Procedimiento> procs, Normalizador n) {
        List<BuscadorTfIdf.Documento<Procedimiento>> docs = new ArrayList<>();
        for (Procedimiento p : procs) {
            List<String> t = new ArrayList<>();
            // titulo y palabras clave pesan doble
            t.addAll(n.terminos(p.getTitulo()));
            t.addAll(n.terminos(p.getTitulo()));
            t.addAll(n.terminos(p.getPalabrasClave()));
            t.addAll(n.terminos(p.getPalabrasClave()));
            t.addAll(n.terminos(p.getProceso()));
            t.addAll(n.terminos(p.getResumen()));
            t.addAll(n.terminos(p.getPasos()));
            docs.add(new BuscadorTfIdf.Documento<>(p, t));
        }
        return new BuscadorTfIdf<>(docs);
    }

    @Transactional(readOnly = true)
    public BuscadorTfIdf<MatrizResponsabilidad> buscadorMatriz(Normalizador n) {
        List<BuscadorTfIdf.Documento<MatrizResponsabilidad>> docs = new ArrayList<>();
        for (MatrizResponsabilidad m : matrizRepository.findAll()) {
            List<String> t = new ArrayList<>();
            t.addAll(n.terminos(m.getTipoIncidencia()));
            t.addAll(n.terminos(m.getTipoIncidencia()));
            t.addAll(n.terminos(m.getPalabrasClave()));
            t.addAll(n.terminos(m.getProceso()));
            docs.add(new BuscadorTfIdf.Documento<>(m, t));
        }
        return new BuscadorTfIdf<>(docs);
    }

    public BuscadorTfIdf<Burbuja> buscadorTarjetas(List<Burbuja> burbujas, Normalizador n) {
        List<BuscadorTfIdf.Documento<Burbuja>> docs = new ArrayList<>();
        for (Burbuja b : burbujas) {
            List<String> t = new ArrayList<>();
            t.addAll(n.terminos(b.getTitulo()));
            t.addAll(n.terminos(b.getTitulo()));
            String etiquetas = String.join(" ", b.getEtiquetas());
            t.addAll(n.terminos(etiquetas));
            t.addAll(n.terminos(etiquetas));
            t.addAll(n.terminos(b.getDescripcion()));
            docs.add(new BuscadorTfIdf.Documento<>(b, t));
        }
        return new BuscadorTfIdf<>(docs);
    }

    /** Respuestas de responsables a casos derivados, que ellos autorizaron como conocimiento citable. */
    public BuscadorTfIdf<Derivacion> buscadorRespuestas(Normalizador n) {
        List<BuscadorTfIdf.Documento<Derivacion>> docs = new ArrayList<>();
        for (Derivacion d : derivacionRepository.findByEstadoAndCompartidaTrue(Derivacion.ATENDIDA)) {
            List<String> t = new ArrayList<>();
            t.addAll(n.terminos(d.getConsulta().getTexto()));
            t.addAll(n.terminos(d.getConsulta().getTexto()));
            t.addAll(n.terminos(d.getComentario()));
            docs.add(new BuscadorTfIdf.Documento<>(d, t));
        }
        return new BuscadorTfIdf<>(docs);
    }
}
