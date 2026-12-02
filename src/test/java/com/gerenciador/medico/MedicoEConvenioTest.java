package com.gerenciador.medico;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MedicoEConvenioTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long especialidadeId;

    @BeforeEach
    void criarEspecialidade() throws Exception {
        especialidadeId = criar("/api/especialidades", "{\"nome\":\"Clínica Geral\"}");
    }

    @Test
    void ufQueNaoExisteDeveSerRecusada() throws Exception {
        postar("/api/medicos", medico("XX", "ana@exemplo.com", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.crmUf").value("deve ser a sigla de um estado brasileiro (ex.: SP, RJ, MG)"));
    }

    @Test
    void ufMinusculaEhAceitaESalvaEmMaiusculas() throws Exception {
        postar("/api/medicos", medico("rj", "ana@exemplo.com", null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.crmUf").value("RJ"));
    }

    @Test
    void telefoneDoMedicoComLetrasDeveSerRecusado() throws Exception {
        postar("/api/medicos", medico("SP", "ana@exemplo.com", "\"abc\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.telefone").exists());
    }

    @Test
    void listagemDeMedicosFiltraPorAtivo() throws Exception {
        long ativo = criar("/api/medicos", medico("SP", "ativo@exemplo.com", null));
        long inativo = criar("/api/medicos", medico("RJ", "inativo@exemplo.com", null));
        mockMvc.perform(patch("/api/medicos/" + inativo + "/inativar"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/medicos?ativo=true&especialidadeId=" + especialidadeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(ativo));

        mockMvc.perform(get("/api/medicos?ativo=false&especialidadeId=" + especialidadeId))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(inativo));

        mockMvc.perform(get("/api/medicos?especialidadeId=" + especialidadeId))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void convenioComFimAntesDoInicioDeveRetornar400() throws Exception {
        postar("/api/convenios", """
                {"nome":"Saúde Mais","registroAns":"412345","tipo":"INDIVIDUAL",
                 "inicioVigencia":"2026-01-01","fimVigencia":"2025-01-01"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fimVigencia").value("não pode ser anterior ao início da vigência"));
    }

    @Test
    void telefoneDoConvenioComLetrasDeveSerRecusado() throws Exception {
        postar("/api/convenios", """
                {"nome":"Saúde Mais","registroAns":"412345","tipo":"INDIVIDUAL",
                 "inicioVigencia":"2026-01-01","telefone":"abc"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.telefone").exists());
    }

    private String medico(String uf, String email, String telefoneJson) {
        return """
                {"nome":"Dra. Ana Souza","crm":"123456","crmUf":"%s",
                 "email":"%s","telefone":%s,"especialidadeId":%d}
                """.formatted(uf, email, telefoneJson, especialidadeId);
    }

    private ResultActions postar(String url, String corpo) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private long criar(String url, String corpo) throws Exception {
        String resposta = postar(url, corpo)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asLong();
    }
}
