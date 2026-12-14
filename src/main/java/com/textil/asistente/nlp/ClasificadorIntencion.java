package com.textil.asistente.nlp;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pasos 3 a 5 del algoritmo: decide que tipo de consulta es, con reglas explicables.
 * Orden: saludo -> accion critica (RN03) -> pedido (RF02) -> incidencia (RF03) -> procedimiento (RF01).
 */
public class ClasificadorIntencion {

    public enum Intencion { SALUDO, CRITICA, PEDIDO, PEDIDO_CODIGO_INVALIDO, PEDIDO_SIN_CODIGO, INCIDENCIA, PROCEDIMIENTO }

    private static final Pattern CODIGO_PEDIDO = Pattern.compile("\\bPED-\\d{4}-\\d{4}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern CODIGO_MAL_FORMADO = Pattern.compile("\\bPED-[A-Z0-9-]+", Pattern.CASE_INSENSITIVE);

    /** Verbos que ordenan una decision operativa. Preguntar "como" hacerlo si se permite; ordenarlo no. */
    private static final Pattern ACCION_CRITICA = Pattern.compile(
            "\\b(deten|detener|detengan|detenga|paraliza|paralizar|paralicen|para la (linea|produccion|maquina)|"
                    + "libera|liberar|liberen|aprueba|aprobar|aprueben|rechaza|rechazar|rechacen|anula|anular|"
                    + "cancela|cancelar|reprograma|reprogramar|despacha|despachar|autoriza|autorizar|"
                    + "elimina|eliminar|cambia (la )?prioridad|cambiar (la )?prioridad|prioriza|priorizar)\\b");

    private static final Pattern PREGUNTA_INFORMATIVA = Pattern.compile("^(como|cual|cuales|que|donde|cuando|quien)\\b");

    private static final Pattern INCIDENCIA = Pattern.compile(
            "\\b(falla|fallo|fallando|averia|averiado|averiada|rompio|roto|rota|rotura|malogro|malograda|malogrado|"
                    + "defecto|defectos|defectuos\\w*|accidente|derrame|derramo|fuga|mancha\\w*|cayo|"
                    + "no funciona|no prende|no enciende|atasc\\w*|atoro|corte de (luz|energia)|apagon|herid\\w*|"
                    + "lesion\\w*|falta\\w*|faltante\\w*|retras\\w*|error|incidencia|incidente|problema|"
                    + "a quien (aviso|llamo|reporto|acudo)|quien (es el )?responsable)\\b");

    private static final Pattern SALUDO = Pattern.compile(
            "^(hola|buenas|buenos dias|buenas tardes|buenas noches|gracias|ok|ayuda|que puedes hacer)( .{0,15})?$");

    private static final Pattern MENCION_PEDIDO = Pattern.compile("\\b(pedido|pedidos|orden de produccion|op)\\b");

    public Intencion clasificar(String texto) {
        String limpio = Normalizador.limpiar(texto);
        if (SALUDO.matcher(limpio).matches()) return Intencion.SALUDO;
        if (esAccionCritica(limpio)) return Intencion.CRITICA;
        if (extraerCodigoPedido(texto).isPresent()) return Intencion.PEDIDO;
        if (CODIGO_MAL_FORMADO.matcher(texto).find()) {
            return Intencion.PEDIDO_CODIGO_INVALIDO;
        }
        if (INCIDENCIA.matcher(limpio).find()) return Intencion.INCIDENCIA;
        if (MENCION_PEDIDO.matcher(limpio).find()) return Intencion.PEDIDO_SIN_CODIGO;
        return Intencion.PROCEDIMIENTO;
    }

    /** Recibe texto ya limpio (sin tildes, minusculas). */
    public boolean esAccionCritica(String limpio) {
        return ACCION_CRITICA.matcher(limpio).find() && !PREGUNTA_INFORMATIVA.matcher(limpio).find();
    }

    public Optional<String> extraerCodigoPedido(String texto) {
        Matcher m = CODIGO_PEDIDO.matcher(texto == null ? "" : texto);
        return m.find() ? Optional.of(m.group().toUpperCase(Locale.ROOT)) : Optional.empty();
    }
}
