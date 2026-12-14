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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Gestion de datos, panel de planeamiento y feedback de respuestas. */
@SpringBootTest
@AutoConfigureMockMvc
class GestionApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String token(String u) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", u, "password", DatosSimulados.CLAVE_DEMO))))
                .andExpect(status().isOk()).andReturn();
        return "Bearer " + json.readTree(r.getResponse().getContentAsString()).at("/data/token").asText();
    }

    private MockHttpServletRequestBuilder conJson(MockHttpServletRequestBuilder b, String token, Object cuerpo) throws Exception {
        return b.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
    }

    private JsonNode data(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).get("data");
    }

    private JsonNode chat(String token, String texto) throws Exception {
        return data(mvc.perform(conJson(post("/api/chat"), token, Map.of("mensaje", texto))).andExpect(status().isOk()).andReturn());
    }

    private Map<String, Object> procedimiento(String codigo, int nivel, String fecha) {
        Map<String, Object> m = new HashMap<>();
        m.put("codigo", codigo); m.put("titulo", "Calibración de la balanza digital de hilado");
        m.put("proceso", "Tejeduría"); m.put("resumen", "Cómo calibrar la balanza digital antes de pesar conos de hilado.");
        m.put("pasos", "Limpia el plato\n\nColoca la pesa patrón de 1 kg\nAjusta hasta que marque 1.000");
        m.put("palabrasClave", "balanza calibrar calibracion pesa patron peso digital");
        m.put("nivelAcceso", nivel); m.put("fechaVigencia", fecha);
        return m;
    }

    @Test
    @DisplayName("PR24 procedimientos: solo supervisor o superior, validaciones y nueva version al editar")
    void procedimientos() throws Exception {
        String rosa = token("rsanchez"), juan = token("jquispe");
        String hoy = LocalDate.now().toString();

        mvc.perform(conJson(post("/api/gestion/procedimientos"), juan, procedimiento("PRO-TEJ-90", 4, hoy))).andExpect(status().isForbidden());
        mvc.perform(conJson(post("/api/gestion/procedimientos"), rosa, procedimiento("PRO-90", 4, hoy))).andExpect(status().isBadRequest());
        mvc.perform(conJson(post("/api/gestion/procedimientos"), rosa, procedimiento("PRO-TEJ-90", 2, hoy))).andExpect(status().isForbidden());

        JsonNode creado = data(mvc.perform(conJson(post("/api/gestion/procedimientos"), rosa, procedimiento("PRO-TEJ-90", 4, hoy)))
                .andExpect(status().isOk()).andReturn());
        assertThat(creado.at("/fuente/version").asText()).isEqualTo("1.0");
        assertThat(creado.get("pasos").asText()).doesNotContain("\n\n");
        mvc.perform(conJson(post("/api/gestion/procedimientos"), rosa, procedimiento("PRO-TEJ-90", 4, hoy))).andExpect(status().isBadRequest());

        JsonNode r = chat(juan, "¿Cómo calibro la balanza digital?");
        assertThat(r.get("tipo").asText()).isEqualTo("PROCEDIMIENTO");
        assertThat(r.at("/procedimiento/codigo").asText()).isEqualTo("PRO-TEJ-90");
        assertThat(r.at("/fuente/version").asText()).isEqualTo("1.0");

        long id = creado.get("id").asLong();
        mvc.perform(conJson(put("/api/gestion/procedimientos/" + id), rosa, procedimiento("PRO-TEJ-90", 4, LocalDate.now().minusDays(3).toString())))
                .andExpect(status().isBadRequest());
        JsonNode editado = data(mvc.perform(conJson(put("/api/gestion/procedimientos/" + id), rosa, procedimiento("PRO-TEJ-90", 4, hoy)))
                .andExpect(status().isOk()).andReturn());
        assertThat(editado.at("/fuente/version").asText()).isEqualTo("1.1");
        assertThat(chat(juan, "¿Cómo calibro la balanza digital?").at("/fuente/version").asText()).isEqualTo("1.1");

        mvc.perform(delete("/api/gestion/procedimientos/" + id).header("Authorization", rosa)).andExpect(status().isOk());
        assertThat(chat(juan, "¿Cómo calibro la balanza digital?").get("tipo").asText()).isNotEqualTo("PROCEDIMIENTO");
    }

    private Map<String, Object> pedido(String codigo, LocalDate entrega) {
        Map<String, Object> m = new HashMap<>();
        m.put("codigo", codigo); m.put("cliente", "Cliente Prueba SAC"); m.put("producto", "Polo jersey prueba");
        m.put("cantidad", 1200); m.put("montoUsd", 9600); m.put("fechaEntrega", entrega.toString());
        m.put("ubicacion", "Planta 1 - Tejeduría circular 3"); m.put("retrasado", false);
        return m;
    }

    @Test
    @DisplayName("PR25 pedidos: alta con 6 etapas, avance en orden, estado y avance recalculados")
    void pedidos() throws Exception {
        String luis = token("lperez");
        mvc.perform(conJson(post("/api/gestion/pedidos"), luis, pedido("PED-2026-0100", LocalDate.now().minusDays(1)))).andExpect(status().isBadRequest());
        mvc.perform(conJson(post("/api/gestion/pedidos"), luis, pedido("PED-26-1", LocalDate.now().plusDays(20)))).andExpect(status().isBadRequest());
        JsonNode p = data(mvc.perform(conJson(post("/api/gestion/pedidos"), luis, pedido("PED-2026-0100", LocalDate.now().plusDays(20))))
                .andExpect(status().isOk()).andReturn());
        assertThat(p.get("estado").asText()).isEqualTo("PENDIENTE");
        assertThat(p.get("etapas")).hasSize(6);
        mvc.perform(conJson(post("/api/gestion/pedidos"), luis, pedido("PED-2026-0100", LocalDate.now().plusDays(20)))).andExpect(status().isBadRequest());

        mvc.perform(conJson(put("/api/gestion/pedidos/PED-2026-0100/etapas/2"), luis, Map.of("avancePct", 50))).andExpect(status().isBadRequest());
        mvc.perform(conJson(put("/api/gestion/pedidos/PED-2026-0100/etapas/1"), luis, Map.of("avancePct", 120))).andExpect(status().isBadRequest());
        mvc.perform(conJson(put("/api/gestion/pedidos/PED-2026-0100/etapas/1"), luis, Map.of("avancePct", 100))).andExpect(status().isOk());
        p = data(mvc.perform(conJson(put("/api/gestion/pedidos/PED-2026-0100/etapas/2"), luis,
                Map.of("avancePct", 40, "ubicacion", "Planta 1 - Tintorería jet 5"))).andExpect(status().isOk()).andReturn());
        assertThat(p.get("estado").asText()).isEqualTo("EN_PROCESO");
        assertThat(p.get("etapaActual").asText()).isEqualTo("Tintorería");
        assertThat(p.get("avancePct").asInt()).isEqualTo(23);
        assertThat(p.at("/fuente/nombre").asText()).contains("lperez");

        JsonNode r = chat(token("jquispe"), "avance del PED-2026-0100");
        assertThat(r.get("tipo").asText()).isEqualTo("PEDIDO");
        assertThat(r.at("/pedido/ubicacion").asText()).isEqualTo("Planta 1 - Tintorería jet 5");
        assertThat(r.at("/pedido/cliente").isNull()).isTrue();

        mvc.perform(delete("/api/gestion/pedidos/PED-2026-0100").header("Authorization", luis)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("PR26 matriz de responsables: alta validada y el asistente la usa con su version")
    void matriz() throws Exception {
        String rosa = token("rsanchez");
        Map<String, Object> m = new HashMap<>();
        m.put("tipoIncidencia", "Rotura de faja transportadora"); m.put("proceso", "Empaque");
        m.put("palabrasClave", "faja transportadora rodillo banda"); m.put("criticidad", "URGENTE");
        m.put("rolResponsable", "Técnico de Empaque"); m.put("rolEscalamiento", "Jefe de Mantenimiento");
        m.put("contacto", "Anexo 640"); m.put("accionInmediata", "Detén la faja con el pulsador de emergencia.");
        mvc.perform(conJson(post("/api/gestion/matriz"), rosa, m)).andExpect(status().isBadRequest());
        m.put("criticidad", "MEDIA");
        JsonNode creado = data(mvc.perform(conJson(post("/api/gestion/matriz"), rosa, m)).andExpect(status().isOk()).andReturn());
        JsonNode r = chat(token("jquispe"), "se rompió la faja transportadora");
        assertThat(r.get("tipo").asText()).isEqualTo("RESPONSABLE");
        assertThat(r.at("/responsable/rolResponsable").asText()).isEqualTo("Técnico de Empaque");

        JsonNode editado = data(mvc.perform(conJson(put("/api/gestion/matriz/" + creado.get("id").asLong()), rosa, m))
                .andExpect(status().isOk()).andReturn());
        assertThat(editado.at("/fuente/version").asText()).isEqualTo("1.1");
        mvc.perform(delete("/api/gestion/matriz/" + creado.get("id").asLong()).header("Authorization", rosa)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("PR27 feedback y panel: solo el autor valora; el panel cuenta pedidos y valoraciones")
    void feedbackYPanel() throws Exception {
        String juan = token("jquispe"), luis = token("lperez");
        long consulta = chat(juan, "¿Cómo preparo el baño de teñido reactivo?").get("consultaId").asLong();
        mvc.perform(conJson(patch("/api/consultas/" + consulta + "/valoracion"), luis, Map.of("util", true))).andExpect(status().isForbidden());
        mvc.perform(conJson(patch("/api/consultas/" + consulta + "/valoracion"), juan, Map.of())).andExpect(status().isBadRequest());
        JsonNode v = data(mvc.perform(conJson(patch("/api/consultas/" + consulta + "/valoracion"), juan, Map.of("util", false)))
                .andExpect(status().isOk()).andReturn());
        assertThat(v.get("valoracion").asInt()).isEqualTo(-1);

        mvc.perform(get("/api/gestion/dashboard").header("Authorization", juan)).andExpect(status().isForbidden());
        JsonNode d = data(mvc.perform(get("/api/gestion/dashboard").header("Authorization", luis)).andExpect(status().isOk()).andReturn());
        long suma = 0;
        for (JsonNode n : d.get("porEstado")) suma += n.asLong();
        assertThat(suma).isEqualTo(d.get("pedidos").asLong());
        assertThat(d.get("noUtiles").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(d.get("ultimasNoUtiles").get(0).get("id").asLong()).isEqualTo(consulta);
        assertThat(d.get("atrasados").size()).isGreaterThan(0);
    }
}
