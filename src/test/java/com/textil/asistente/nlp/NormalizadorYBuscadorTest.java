package com.textil.asistente.nlp;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class NormalizadorYBuscadorTest {

    private final Normalizador n = new Normalizador(Map.of("tenido", "tintoreria", "agujas", "aguja"));

    @Test
    void quitaTildesPalabrasVaciasYAplicaSinonimos() {
        assertThat(n.terminos("¿Cómo hago el TEÑIDO de las agujas?")).containsExactly("tintoreria", "aguja");
    }

    @Test
    void pluralesSeReducenARaiz() {
        assertThat(Normalizador.raiz("maquinas")).isEqualTo("maquina");
        assertThat(Normalizador.raiz("colores")).isEqualTo("color");
    }

    @Test
    void rankeaElDocumentoMasParecidoPrimero() {
        var b = new BuscadorTfIdf<>(List.of(
                new BuscadorTfIdf.Documento<>("limpieza", n.terminos("limpieza maquina jet tintoreria filtro")),
                new BuscadorTfIdf.Documento<>("corte", n.terminos("tendido corte tela cortadora")),
                new BuscadorTfIdf.Documento<>("aguja", n.terminos("cambio aguja maquina costura"))));
        var r = b.buscar(n.terminos("limpieza de la maquina de tintoreria"));
        assertThat(r.get(0).item()).isEqualTo("limpieza");
        assertThat(r.get(0).puntaje()).isGreaterThan(0.7);
    }

    @Test
    void consultaSinRelacionTienePuntajeBajo() {
        var b = new BuscadorTfIdf<>(List.of(
                new BuscadorTfIdf.Documento<>("limpieza", n.terminos("limpieza maquina jet tintoreria filtro"))));
        var r = b.buscar(n.terminos("precio del algodon manana"));
        assertThat(r).isEmpty();
    }
}
