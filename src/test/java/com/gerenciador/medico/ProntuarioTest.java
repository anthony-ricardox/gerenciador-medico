package com.gerenciador.medico;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProntuarioTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long pacienteId;

    @BeforeEach
    void criarPaciente() throws Exception {
        String resposta = mockMvc.perform(post("/api/pacientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"João Silva","cpf":"52998224725","dataNascimento":"1990-05-20"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        pacienteId = objectMapper.readTree(resposta).get("id").asLong();
    }

    @Test
    void pacienteNovoJaGanhaProntuarioVazio() throws Exception {
        mockMvc.perform(get("/api/pacientes/" + pacienteId + "/prontuario"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pacienteNome").value("João Silva"))
                .andExpect(jsonPath("$.tipoSanguineo").value(nullValue()));
    }

    @Test
    void deveAtualizarProntuario() throws Exception {
        mockMvc.perform(put("/api/pacientes/" + pacienteId + "/prontuario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipoSanguineo":"B_POSITIVO","alergias":"Dipirona","medicamentosEmUso":"Losartana 50mg"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoSanguineo").value("B_POSITIVO"));

        mockMvc.perform(get("/api/pacientes/" + pacienteId + "/prontuario"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alergias").value("Dipirona"))
                .andExpect(jsonPath("$.medicamentosEmUso").value("Losartana 50mg"));
    }

    @Test
    void deveRetornar404ParaPacienteInexistente() throws Exception {
        mockMvc.perform(get("/api/pacientes/999999/prontuario"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Paciente não encontrado: 999999"));
    }

    @Test
    void tipoSanguineoInvalidoDeveListarOsValoresAceitos() throws Exception {
        mockMvc.perform(put("/api/pacientes/" + pacienteId + "/prontuario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipoSanguineo\":\"Z_POSITIVO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tipoSanguineo").value(containsString("B_POSITIVO")));
    }
}
