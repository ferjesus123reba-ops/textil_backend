package com.textil.asistente;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.textil.asistente.config.DatosSimulados;
import com.textil.asistente.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de la ampliacion: registro, piramide, burbujas, adjuntos y mensajes con @. */
@SpringBootTest
@AutoConfigureMockMvc
class AmpliacionApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UsuarioRepository usuarios;

    private String token(String u) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", u, "password", DatosSimulados.CLAVE_DEMO))))
                .andExpect(status().isOk()).andReturn();
        return "Bearer " + json.readTree(r.getResponse().getContentAsString()).at("/data/token").asText();
    }

    private JsonNode data(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString()).get("data");
    }

    private Map<String, Object> registro(String apodo, String email, String celular, long rolId) {
        Map<String, Object> m = new HashMap<>();
        m.put("nombres", "Ana"); m.put("apellidos", "Torres Vega"); m.put("apodo", apodo); m.put("email", email);
        m.put("celular", celular); m.put("rolId", rolId); m.put("area", "Corte");
        m.put("password", "Textil2026x"); m.put("confirmar", "Textil2026x");
        return m;
    }

    private long rolId(String codigo) {
        return usuarios.findAll().stream().filter(u -> u.getRol().getCodigo().equals(codigo)).findFirst().orElseThrow().getRol().getId();
    }

    @Test
    @DisplayName("PR15 registro en 3 etapas: valido, celular invalido, apodo repetido o con @")
    void pr15_registro() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(registro("ana.t", "ana@textil.pe", "912345678", rolId("OPERARIO")))))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"ana@textil.pe\",\"password\":\"Textil2026x\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(registro("otra", "otra@textil.pe", "812345678", rolId("OPERARIO")))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(registro("juan", "juan2@textil.pe", "912345678", rolId("OPERARIO")))))
                .andExpect(status().isBadRequest());        // El apodo no admite @ (el sistema lo agrega al mencionar)
        for (String malo : new String[]{"@ana2", "@@ana2", "ana@2"}) {
            mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(registro(malo, "x" + malo.length() + "@textil.pe", "912345670", rolId("OPERARIO")))))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("PR16 RN03: un rol de nivel alto queda pendiente hasta que Gerencia lo apruebe")
    void pr16_registroNivelAlto() throws Exception {
        JsonNode r = data(mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(registro("jefe.x", "jefe@textil.pe", "998877665", rolId("GERENCIA")))))
                .andExpect(status().isOk()).andReturn());
        assertThat(r.get("requiereAprobacion").asBoolean()).isTrue();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"jefe@textil.pe\",\"password\":\"Textil2026x\"}")).andExpect(status().isBadRequest());
        long id = usuarios.findByApodoIgnoreCase("jefe.x").orElseThrow().getId();
        mvc.perform(patch("/api/usuarios/" + id + "/aprobar").header("Authorization", token("rsanchez"))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/usuarios/" + id + "/aprobar").header("Authorization", token("mlujan"))).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"jefe@textil.pe\",\"password\":\"Textil2026x\"}")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("PR17 jerarquia: el supervisor ve el tablero del operario, el operario no ve el del supervisor")
    void pr17_visibilidadTableros() throws Exception {
        long juan = usuarios.findByUsername("jquispe").orElseThrow().getId();
        long rosa = usuarios.findByUsername("rsanchez").orElseThrow().getId();
        JsonNode t = data(mvc.perform(get("/api/tablero?usuarioId=" + juan).header("Authorization", token("rsanchez")))
                .andExpect(status().isOk()).andReturn());
        assertThat(t.get("editable").asBoolean()).isFalse();
        assertThat(t.get("burbujas").size()).isGreaterThan(0);
        mvc.perform(get("/api/tablero?usuarioId=" + rosa).header("Authorization", token("jquispe"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PR18 burbujas: crear, validar fecha, conectar, no autoconectar, solo el dueno edita")
    void pr18_burbujas() throws Exception {
        String t = token("mflores");
        long a = data(mvc.perform(post("/api/burbujas").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Lote 45 en jet 4\",\"etiquetas\":[\"Lote\",\"tintoreria\"]}")).andExpect(status().isOk()).andReturn()).get("id").asLong();
        long b = data(mvc.perform(post("/api/burbujas").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Revisar pH\"}")).andExpect(status().isOk()).andReturn()).get("id").asLong();
        mvc.perform(post("/api/burbujas").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Vieja\",\"fechaEntrega\":\"2020-01-01\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/burbujas").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"  \"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/conexiones").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"origenId\":" + a + ",\"destinoId\":" + a + "}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/conexiones").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"origenId\":" + a + ",\"destinoId\":" + b + "}")).andExpect(status().isOk());
        JsonNode editada = data(mvc.perform(put("/api/burbujas/" + a).header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Lote 45 en jet 4\",\"descripcion\":\"Tono aprobado\"}")).andExpect(status().isOk()).andReturn());
        assertThat(editada.get("version").asInt()).isEqualTo(2);
        mvc.perform(put("/api/burbujas/" + a).header("Authorization", token("rsanchez")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"hack\"}")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PR19 adjuntos: imagen valida se guarda; tipo no permitido se rechaza")
    void pr19_adjuntos() throws Exception {
        String t = token("jquispe");
        long id = data(mvc.perform(post("/api/burbujas").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Foto de la falla\"}")).andExpect(status().isOk()).andReturn()).get("id").asLong();
        JsonNode b = data(mvc.perform(multipart("/api/burbujas/" + id + "/adjuntos")
                .file(new MockMultipartFile("archivo", "falla.png", "image/png", new byte[]{1, 2, 3})).header("Authorization", t))
                .andExpect(status().isOk()).andReturn());
        long adj = b.at("/adjuntos/0/id").asLong();
        assertThat(b.at("/adjuntos/0/tipo").asText()).isEqualTo("IMAGEN");
        mvc.perform(get("/api/adjuntos/" + adj).header("Authorization", token("rsanchez"))).andExpect(status().isOk());
        mvc.perform(multipart("/api/burbujas/" + id + "/adjuntos")
                .file(new MockMultipartFile("archivo", "virus.exe", "application/octet-stream", new byte[]{1})).header("Authorization", t))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PR20 mensajes con @: solo los involucrados ven y responden")
    void pr20_mensajes() throws Exception {
        JsonNode m = data(mvc.perform(post("/api/mensajes").header("Authorization", token("rsanchez")).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("texto", "¿A qué hora termina el teñido del lote 45? @mary")))).andExpect(status().isOk()).andReturn());
        long hilo = m.get("id").asLong();
        assertThat(data(mvc.perform(get("/api/mensajes").header("Authorization", token("mflores"))).andReturn()).toString()).contains("lote 45");
        assertThat(data(mvc.perform(get("/api/mensajes").header("Authorization", token("mlujan"))).andReturn()).toString()).doesNotContain("lote 45");
        mvc.perform(post("/api/mensajes").header("Authorization", token("mflores")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"texto\":\"A las 5 pm\",\"hiloId\":" + hilo + "}")).andExpect(status().isOk());
        mvc.perform(post("/api/mensajes").header("Authorization", token("mlujan")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"texto\":\"yo tambien\",\"hiloId\":" + hilo + "}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/mensajes").header("Authorization", token("rsanchez")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"texto\":\"sin mencion\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/mensajes").header("Authorization", token("rsanchez")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"texto\":\"hola @nadie123\"}")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PR21 el asistente consulta tarjetas visibles y las cita como fuente")
    void pr21_asistenteTarjetas() throws Exception {
        JsonNode r = data(mvc.perform(post("/api/chat").header("Authorization", token("jquispe")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"mensaje\":\"cuando es la capacitacion de las remalladoras nuevas\"}")).andExpect(status().isOk()).andReturn());
        // La tarjeta es de la supervisora (nivel superior): el operario no la ve, asi que no debe citarla
        assertThat(r.get("tipo").asText()).isNotEqualTo("TARJETA");
        JsonNode s = data(mvc.perform(post("/api/chat").header("Authorization", token("rsanchez")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"mensaje\":\"cuando es la capacitacion de las remalladoras nuevas\"}")).andExpect(status().isOk()).andReturn());
        assertThat(s.get("tipo").asText()).isEqualTo("TARJETA");
        assertThat(s.at("/fuente/tipo").asText()).isEqualTo("TARJETA");
        assertThat(s.at("/fuente/version").asText()).isNotBlank();
    }
}
