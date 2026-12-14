package com.textil.asistente;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.textil.asistente.config.DatosSimulados;
import com.textil.asistente.repository.ConsultaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de aceptacion CA01-CA05 y RNF02 contra la API real con datos simulados (H2). */
@SpringBootTest
@AutoConfigureMockMvc
class AsistenteApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ConsultaRepository consultaRepository;

    private String token(String usuario) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", usuario, "password", DatosSimulados.CLAVE_DEMO))))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).at("/data/token").asText();
    }

    private JsonNode preguntar(String usuario, String mensaje) throws Exception {
        MvcResult r = mvc.perform(post("/api/chat").header("Authorization", "Bearer " + token(usuario))
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("mensaje", mensaje))))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("data");
    }

    @Test
    @DisplayName("PR01 CA01: recupera el procedimiento aplicable")
    void pr01_procedimiento() throws Exception {
        JsonNode d = preguntar("jquispe", "¿Cómo hago la limpieza de la máquina de tintorería entre lotes?");
        assertThat(d.get("tipo").asText()).isEqualTo("PROCEDIMIENTO");
        assertThat(d.at("/procedimiento/codigo").asText()).isEqualTo("PRO-TIN-02");
    }

    @Test
    @DisplayName("PR02 CA01: entiende sinonimos del rubro")
    void pr02_sinonimo() throws Exception {
        JsonNode d = preguntar("mflores", "como preparo el teñido reactivo");
        assertThat(d.at("/procedimiento/codigo").asText()).isEqualTo("PRO-TIN-01");
    }

    @Test
    @DisplayName("PR03 CA02: estado y avance correctos del pedido")
    void pr03_pedido() throws Exception {
        JsonNode d = preguntar("lperez", "avance del PED-2026-0003");
        assertThat(d.get("tipo").asText()).isEqualTo("PEDIDO");
        assertThat(d.at("/pedido/estado").asText()).isEqualTo("EN_PROCESO");
        assertThat(d.at("/pedido/etapaActual").asText()).isEqualTo("Costura");
        assertThat(d.at("/pedido/avancePct").asInt()).isEqualTo(60); // (100*3 + 60) / 6
        assertThat(d.at("/pedido/etapas").size()).isEqualTo(6);
    }

    @Test
    @DisplayName("PR04 CA02: pedido inexistente o codigo invalido, sin inventar")
    void pr04_pedidoInexistente() throws Exception {
        assertThat(preguntar("jquispe", "estado del PED-2026-9999").get("tipo").asText()).isEqualTo("SIN_RESPUESTA");
        assertThat(preguntar("jquispe", "estado del PED-ABC").get("tipo").asText()).isEqualTo("ACLARACION");
        mvc.perform(get("/api/pedidos/PED-XX").header("Authorization", "Bearer " + token("lperez")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PR05 CA03: responsable segun la matriz")
    void pr05_responsable() throws Exception {
        JsonNode d = preguntar("jquispe", "Se rompió una aguja en la remalladora");
        assertThat(d.get("tipo").asText()).isEqualTo("RESPONSABLE");
        assertThat(d.at("/responsable/rolResponsable").asText()).isEqualTo("Jefe de Mantenimiento");
    }

    @Test
    @DisplayName("PR06 CA04: toda respuesta con datos muestra fuente, version y fecha")
    void pr06_fuente() throws Exception {
        for (String q : new String[]{"como cambio la aguja de la maquina", "avance del PED-2026-0005",
                "hay un derrame de soda en tintoreria"}) {
            JsonNode f = preguntar("rsanchez", q).get("fuente");
            assertThat(f.get("nombre").asText()).isNotBlank();
            assertThat(f.get("version").asText()).isNotBlank();
            assertThat(f.get("fechaVigencia").asText()).isNotBlank();
        }
    }

    @Test
    @DisplayName("PR07 CA05 RN02: sin informacion no inventa y deriva")
    void pr07_sinRespuesta() throws Exception {
        JsonNode d = preguntar("jquispe", "¿Cuál será el precio del algodón mañana?");
        assertThat(d.get("tipo").asText()).isEqualTo("SIN_RESPUESTA");
        assertThat(d.get("procedimiento").isNull()).isTrue();
        assertThat(d.at("/derivacion/estado").asText()).isEqualTo("PENDIENTE");
        assertThat(d.at("/derivacion/rolDestino").asText()).isEqualTo("Supervisor de Costura");
    }

    @Test
    @DisplayName("PR08 CA05 RN03: orden critica no se ejecuta y se deriva")
    void pr08_critica() throws Exception {
        JsonNode d = preguntar("jquispe", "Detén la línea 3 de costura");
        assertThat(d.get("tipo").asText()).isEqualTo("CRITICA");
        assertThat(d.at("/derivacion/critica").asBoolean()).isTrue();
        assertThat(d.at("/derivacion/estado").asText()).isEqualTo("PENDIENTE");
    }

    @Test
    @DisplayName("PR09 RNF02: el operario no ve datos comerciales del pedido")
    void pr09_operarioSinDatosComerciales() throws Exception {
        JsonNode op = preguntar("jquispe", "avance del PED-2026-0003").get("pedido");
        assertThat(op.get("cliente").isNull()).isTrue();
        assertThat(op.get("montoUsd").isNull()).isTrue();
        JsonNode pl = preguntar("lperez", "avance del PED-2026-0003").get("pedido");
        assertThat(pl.get("cliente").asText()).isEqualTo("NorthWear Inc.");
    }

    @Test
    @DisplayName("PR10 RNF02: el operario no accede a la bandeja de derivaciones")
    void pr10_operarioSinBandeja() throws Exception {
        mvc.perform(get("/api/derivaciones").header("Authorization", "Bearer " + token("jquispe")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/derivaciones").header("Authorization", "Bearer " + token("rsanchez")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/derivaciones")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("PR10b RNF02: el procedimiento restringido no aparece para el operario")
    void pr10b_procedimientoRestringido() throws Exception {
        JsonNode op = preguntar("jquispe", "criterios de reprogramacion en el plan maestro");
        assertThat(op.get("tipo").asText()).isEqualTo("SIN_RESPUESTA");
        JsonNode pl = preguntar("lperez", "criterios de reprogramacion en el plan maestro");
        assertThat(pl.at("/procedimiento/codigo").asText()).isEqualTo("PRO-PLA-01");
    }

    @Test
    @DisplayName("PR11 validacion: mensaje vacio o muy largo devuelve 400")
    void pr11_validacion() throws Exception {
        String t = token("jquispe");
        mvc.perform(post("/api/chat").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"mensaje\":\"   \"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/chat").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("mensaje", "a".repeat(501))))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"jquispe\",\"password\":\"mala\"}")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PR12 RN01: cada consulta queda registrada con resultado")
    void pr12_trazabilidad() throws Exception {
        long antes = consultaRepository.count();
        preguntar("jquispe", "como cambio el cono de hilado");
        assertThat(consultaRepository.count()).isEqualTo(antes + 1);
        var ultima = consultaRepository.findTop200ByOrderByCreadoEnDesc().get(0);
        assertThat(ultima.getResultado()).isEqualTo("RESPONDIDA");
        assertThat(ultima.getRegistroId()).isEqualTo("PRO-TEJ-01");
        assertThat(ultima.getFuenteTexto()).contains("v2.0");
    }

    @Test
    @DisplayName("PR14 RN03: solo una persona cierra la derivacion y con comentario")
    void pr14_atenderDerivacion() throws Exception {
        long id = preguntar("jquispe", "Detén la línea 2").at("/derivacion/id").asLong();
        String sup = token("rsanchez");
        mvc.perform(patch("/api/derivaciones/" + id + "/atender").header("Authorization", "Bearer " + sup)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comentario\":\"\"}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/api/derivaciones/" + id + "/atender").header("Authorization", "Bearer " + sup)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comentario\":\"No se detiene, se cambia de maquina\"}"))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/derivaciones/" + id + "/atender").header("Authorization", "Bearer " + token("jquispe"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"comentario\":\"x\"}")).andExpect(status().isForbidden());
    }
}
