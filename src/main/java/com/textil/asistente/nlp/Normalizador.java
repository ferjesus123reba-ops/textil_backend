package com.textil.asistente.nlp;

import java.text.Normalizer;
import java.util.*;

/**
 * Paso 2 del algoritmo: convierte un texto libre en una lista de terminos comparables.
 * minusculas -> sin tildes -> sin signos -> sin palabras vacias -> sinonimos del rubro -> raiz simple.
 */
public class Normalizador {

    private static final Set<String> PALABRAS_VACIAS = new HashSet<>(Arrays.asList(
            "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del", "al", "a", "en", "y", "o", "u",
            "que", "como", "cual", "cuales", "cuando", "donde", "quien", "quienes", "por", "para", "con", "sin",
            "se", "me", "mi", "mis", "te", "tu", "su", "sus", "lo", "le", "les", "es", "son", "esta", "estan",
            "este", "esto", "ese", "eso", "hay", "debo", "debe", "deben", "hago", "hacer", "hace", "puedo",
            "tengo", "tiene", "necesito", "quiero", "saber", "favor", "porfa", "hola", "buenas", "buenos",
            "dias", "tardes", "noches", "gracias", "ya", "muy", "mas", "pero", "si", "no", "ha", "han", "fue",
            "ser", "estar", "nos", "nuestro", "nuestra", "aviso", "avisar", "aviso", "responsable", "encargado",
            "problema", "incidencia", "incidente", "consulta", "pregunta", "ayuda", "ayudame", "dime", "decir",
            "correcta", "correcto", "forma", "manera", "paso", "pasos", "procedimiento", "proceso", "realizo",
            "realizar", "reporto", "reportar", "acudo", "llamo", "llamar", "ahora", "hoy", "pongo", "poner", "usar", "uso", "nuevo", "nueva", "companero", "companera",
            "trabajador", "trabajadora", "algo", "alguien", "bien", "mal", "rapido", "solo", "sola"));

    private final Map<String, String> sinonimos;

    public Normalizador(Map<String, String> sinonimos) {
        this.sinonimos = sinonimos == null ? Map.of() : sinonimos;
    }

    /** Minusculas, sin tildes y sin signos (se conserva la enie como n). */
    public static String limpiar(String texto) {
        if (texto == null) return "";
        String s = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return s.replaceAll("[^a-z0-9\\-]+", " ").replaceAll("\\s+", " ").trim();
    }

    public List<String> terminos(String texto) {
        List<String> out = new ArrayList<>();
        for (String t : limpiar(texto).split("[\\s\\-]+")) {
            if (t.length() < 2 || PALABRAS_VACIAS.contains(t)) continue;
            t = sinonimos.getOrDefault(t, t);
            t = raiz(t);
            t = sinonimos.getOrDefault(t, t);
            if (!PALABRAS_VACIAS.contains(t)) out.add(t);
        }
        return out;
    }

    /** Raiz muy simple para plurales: "agujas" -> "aguja", "colores" -> "color". */
    static String raiz(String t) {
        if (t.matches("\\d+")) return t;
        if (t.length() > 5 && t.endsWith("es") && !t.endsWith("ies")) {
            String base = t.substring(0, t.length() - 2);
            if (base.endsWith("r") || base.endsWith("l") || base.endsWith("n") || base.endsWith("d")) return base;
        }
        if (t.length() > 4 && t.endsWith("s")) return t.substring(0, t.length() - 1);
        return t;
    }
}
