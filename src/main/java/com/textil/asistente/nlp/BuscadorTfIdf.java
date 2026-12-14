package com.textil.asistente.nlp;

import java.util.*;

/**
 * Pasos 6 y 7 del algoritmo: similitud entre la consulta y cada documento.
 *
 * puntaje = 0.7 * cobertura + 0.3 * coseno
 *  - cobertura: que parte de la consulta (ponderada por IDF) aparece en el documento.
 *    Una palabra que no existe en ningun documento pesa mucho y baja la cobertura:
 *    asi el asistente reconoce cuando NO tiene informacion (RN02).
 *  - coseno: similitud TF-IDF clasica entre consulta y documento.
 */
public class BuscadorTfIdf<T> {

    public record Documento<T>(T item, List<String> terminos) {}
    public record Resultado<T>(T item, double puntaje) {}

    private final List<Documento<T>> documentos;
    private final Map<String, Integer> frecuenciaDoc = new HashMap<>();

    public BuscadorTfIdf(List<Documento<T>> documentos) {
        this.documentos = documentos;
        for (Documento<T> d : documentos) {
            for (String t : new HashSet<>(d.terminos())) frecuenciaDoc.merge(t, 1, Integer::sum);
        }
    }

    double idf(String termino) {
        int n = documentos.size();
        int df = frecuenciaDoc.getOrDefault(termino, 0);
        return Math.log((n + 1.0) / (df + 1.0)) + 1.0;
    }

    private Map<String, Double> vector(List<String> terminos) {
        Map<String, Integer> tf = new HashMap<>();
        for (String t : terminos) tf.merge(t, 1, Integer::sum);
        Map<String, Double> v = new HashMap<>();
        tf.forEach((t, c) -> v.put(t, (1 + Math.log(c)) * idf(t)));
        return v;
    }

    public List<Resultado<T>> buscar(List<String> consulta) {
        if (consulta.isEmpty() || documentos.isEmpty()) return List.of();
        Set<String> unicos = new LinkedHashSet<>(consulta);
        Map<String, Double> vq = vector(consulta);
        double normaQ = norma(vq);
        double pesoTotal = unicos.stream().mapToDouble(this::idf).sum();

        List<Resultado<T>> res = new ArrayList<>();
        for (Documento<T> d : documentos) {
            Set<String> terminosDoc = new HashSet<>(d.terminos());
            double cubierto = unicos.stream().filter(terminosDoc::contains).mapToDouble(this::idf).sum();
            double cobertura = pesoTotal == 0 ? 0 : cubierto / pesoTotal;

            Map<String, Double> vd = vector(d.terminos());
            double punto = 0;
            for (var e : vq.entrySet()) punto += e.getValue() * vd.getOrDefault(e.getKey(), 0.0);
            double coseno = (normaQ == 0 || norma(vd) == 0) ? 0 : punto / (normaQ * norma(vd));

            double puntaje = 0.7 * cobertura + 0.3 * coseno;
            if (puntaje > 0) res.add(new Resultado<>(d.item(), Math.round(puntaje * 1000) / 1000.0));
        }
        res.sort(Comparator.comparingDouble((Resultado<T> r) -> r.puntaje()).reversed());
        return res;
    }

    private static double norma(Map<String, Double> v) {
        return Math.sqrt(v.values().stream().mapToDouble(x -> x * x).sum());
    }
}
