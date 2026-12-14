package com.textil.asistente;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.textil.asistente.repository.BurbujaRepository;
import com.textil.asistente.repository.MensajeRepository;
import com.textil.asistente.repository.PedidoRepository;
import com.textil.asistente.repository.ProcedimientoRepository;
import com.textil.asistente.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Con app.datos.ejemplo=false (valor por defecto): sin datos de prueba, solo roles, sinonimos y un usuario de Gerencia. */
@SpringBootTest(properties = {
        "app.datos.ejemplo=false",
        "app.admin.usuario=gerente", "app.admin.clave=ClaveInicial2026",
        "spring.datasource.url=jdbc:h2:mem:textilsinejemplo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class SinDatosEjemploTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UsuarioRepository usuarios;
    @Autowired BurbujaRepository burbujas;
    @Autowired MensajeRepository mensajes;
    @Autowired ProcedimientoRepository procedimientos;
    @Autowired PedidoRepository pedidos;

    @Test
    @DisplayName("PR22 sin datos de ejemplo: no hay datos de prueba y el asistente no inventa")
    void sinDatosEjemplo() throws Exception {
        assertThat(usuarios.count()).isEqualTo(1);
        assertThat(usuarios.findByUsername("gerente").orElseThrow().getRol().getNivel()).isEqualTo(1);
        assertThat(usuarios.findByUsername("rsanchez")).isEmpty();
        assertThat(burbujas.count()).isZero();
        assertThat(mensajes.count()).isZero();
        assertThat(procedimientos.count()).isZero();
        assertThat(pedidos.count()).isZero();

        mvc.perform(get("/api/auth/usuarios-demo")).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(0));

        String r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", "gerente", "password", "ClaveInicial2026"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = "Bearer " + json.readTree(r).at("/data/token").asText();
        mvc.perform(post("/api/chat").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("mensaje", "Avance del PED-2026-0003"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.pedido").doesNotExist());
        mvc.perform(post("/api/chat").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("mensaje", "Como preparo el bano de tenido reactivo"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.tipo").value("SIN_RESPUESTA"));
        mvc.perform(post("/api/chat").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("mensaje", "Se rompio una aguja en la remalladora"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.tipo").value("SIN_RESPUESTA"));
    }
}
