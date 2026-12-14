package com.textil.asistente.nlp;

import com.textil.asistente.nlp.ClasificadorIntencion.Intencion;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClasificadorIntencionTest {

    private final ClasificadorIntencion c = new ClasificadorIntencion();

    @Test
    void detectaPedidoPorCodigo() {
        assertThat(c.clasificar("¿Cuál es el avance del ped-2026-0003?")).isEqualTo(Intencion.PEDIDO);
        assertThat(c.extraerCodigoPedido("avance del ped-2026-0003")).contains("PED-2026-0003");
    }

    @Test
    void codigoMalFormadoPideCorreccion() {
        assertThat(c.clasificar("estado del PED-ABC")).isEqualTo(Intencion.PEDIDO_CODIGO_INVALIDO);
    }

    @Test
    void pedidoSinCodigoPideAclaracion() {
        assertThat(c.clasificar("¿cómo va mi pedido?")).isEqualTo(Intencion.PEDIDO_SIN_CODIGO);
    }

    @Test
    void ordenCriticaSeDetectaRN03() {
        assertThat(c.clasificar("Detén la línea 3 de costura")).isEqualTo(Intencion.CRITICA);
        assertThat(c.clasificar("libera el lote 45 de tintorería")).isEqualTo(Intencion.CRITICA);
        assertThat(c.clasificar("cambia la prioridad del PED-2026-0004")).isEqualTo(Intencion.CRITICA);
    }

    @Test
    void preguntarComoHacerAlgoNoEsOrdenCritica() {
        assertThat(c.clasificar("¿Cómo detengo la máquina de forma segura?")).isNotEqualTo(Intencion.CRITICA);
    }

    @Test
    void detectaIncidencia() {
        assertThat(c.clasificar("Se rompió una aguja en costura")).isEqualTo(Intencion.INCIDENCIA);
        assertThat(c.clasificar("hay un derrame de soda en tintorería")).isEqualTo(Intencion.INCIDENCIA);
    }

    @Test
    void procedimientoPorDefecto() {
        assertThat(c.clasificar("¿Cómo preparo el baño de teñido reactivo?")).isEqualTo(Intencion.PROCEDIMIENTO);
    }

    @Test
    void saludo() {
        assertThat(c.clasificar("Hola")).isEqualTo(Intencion.SALUDO);
    }
}
