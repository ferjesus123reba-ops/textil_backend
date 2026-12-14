package com.textil.asistente;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.textil.asistente.config.DatosSimulados;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** RF05 cerrado: la respuesta del responsable vuelve a quien pregunto y queda como conocimiento citable (RF04). */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RespuestaDerivacionTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String token(String usuario) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", usuario, "password", DatosSimulados.CLAVE_DEMO))))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).at("/data/token").asText();
    }

    private JsonNode llamar(String usuario, MockHttpServletRequestBuilder req) throws Exception {
        MvcResult r = mvc.perform(req.header("Authorization", "Bearer " + token(usuario)).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(r.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("data");
    }

    private JsonNode preguntar(String usuario, String mensaje) throws Exception {
        return llamar(usuario, post("/api/chat").content(json.writeValueAsString(Map.of("mensaje", mensaje))));
    }

    @Test
    @DisplayName("PR28 RF05: el solicitante recibe la respuesta del responsable y luego la marca como vista")
    void pr28_respuestaLlegaAlSolicitante() throws Exception {
        JsonNode r = preguntar("mflores", "¿Cuándo es la capacitación de remalladoras?");
        assertThat(r.get("tipo").asText()).isEqualTo("SIN_RESPUESTA");
        long id = r.at("/derivacion/id").asLong();

        assertThat(llamar("mflores", get("/api/derivaciones/mias/nuevas"))).isEmpty();
        llamar("rsanchez", patch("/api/derivaciones/" + id + "/atender")
                .content("{\"comentario\":\"Es el 15 de diciembre a las 2:00 PM en la sala de Costura\"}"));

        JsonNode nuevas = llamar("mflores", get("/api/derivaciones/mias/nuevas"));
        assertThat(nuevas).hasSize(1);
        assertThat(nuevas.get(0).get("consultaId").asLong()).isEqualTo(r.get("consultaId").asLong());
        assertThat(nuevas.get(0).get("comentario").asText()).contains("15 de diciembre");
        assertThat(nuevas.get(0).get("atendidoPor").asText()).isNotBlank();

        // Otro usuario no ve las derivaciones de mflores
        assertThat(llamar("jquispe", get("/api/derivaciones/mias")).findValues("id").stream().map(JsonNode::asLong))
                .doesNotContain(id);

        assertThat(llamar("mflores", patch("/api/derivaciones/mias/vistas")).asInt()).isEqualTo(1);
        assertThat(llamar("mflores", get("/api/derivaciones/mias/nuevas"))).isEmpty();
        JsonNode mias = llamar("mflores", get("/api/derivaciones/mias"));
        assertThat(mias.get(0).get("estado").asText()).isEqualTo("ATENDIDA");
        assertThat(mias.get(0).get("vistoSolicitante").asBoolean()).isTrue();

        // RF04: la respuesta queda como conocimiento citable para la siguiente persona
        JsonNode otra = preguntar("jquispe", "cuando es la capacitacion de remalladoras");
        assertThat(otra.get("tipo").asText()).isEqualTo("RESPUESTA_RESPONSABLE");
        assertThat(otra.get("mensaje").asText()).contains("15 de diciembre");
        assertThat(otra.at("/fuente/tipo").asText()).isEqualTo("DERIVACION");
        assertThat(otra.at("/fuente/nombre").asText()).contains("caso #" + id);
    }

    @Test
    @DisplayName("PR29 RN03: la respuesta a una decision critica llega al solicitante pero no se reutiliza")
    void pr29_criticaNoSeComparte() throws Exception {
        long id = preguntar("jquispe", "Despacha el lote de polos piqué hoy").at("/derivacion/id").asLong();
        JsonNode d = llamar("rsanchez", patch("/api/derivaciones/" + id + "/atender")
                .content("{\"comentario\":\"No, primero termina control de calidad\",\"compartir\":true}"));
        assertThat(d.get("compartida").asBoolean()).isFalse();
        assertThat(llamar("jquispe", get("/api/derivaciones/mias/nuevas")).findValues("id").stream().map(JsonNode::asLong))
                .contains(id);
        assertThat(preguntar("jquispe", "Despacha el lote de polos piqué hoy").get("tipo").asText()).isEqualTo("CRITICA");
    }
}
