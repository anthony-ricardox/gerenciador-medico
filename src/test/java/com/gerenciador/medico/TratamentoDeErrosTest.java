package com.gerenciador.medico;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TratamentoDeErrosTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void ordenacaoPorCampoInexistenteDeveRetornar400() throws Exception {
        mockMvc.perform(get("/api/medicos?sort=campoQueNaoExiste"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sort").value("não é possível ordenar por: campoQueNaoExiste"));

        mockMvc.perform(get("/api/agendamentos?sort=campoQueNaoExiste,desc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sort").value("não é possível ordenar por: campoQueNaoExiste"));

        mockMvc.perform(get("/api/pacientes?sort=campoQueNaoExiste"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sort").value("não é possível ordenar por: campoQueNaoExiste"));

        mockMvc.perform(get("/api/convenios?sort=campoQueNaoExiste"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sort").value("não é possível ordenar por: campoQueNaoExiste"));
    }

    @Test
    void ordenacaoPorCampoValidoContinuaFuncionando() throws Exception {
        mockMvc.perform(get("/api/agendamentos?sort=dataHora,desc"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/medicos?sort=nome,asc"))
                .andExpect(status().isOk());
    }

    @Test
    void idComTextoNaUrlDeveExplicarOErro() throws Exception {
        mockMvc.perform(get("/api/medicos/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("deve ser um número"));
    }

    @Test
    void statusInexistenteNoFiltroDeveListarOsValoresAceitos() throws Exception {
        mockMvc.perform(get("/api/agendamentos?status=XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").value(containsString("AGENDADO")));
    }

    @Test
    void dataInvalidaNoFiltroDeveMostrarOFormato() throws Exception {
        mockMvc.perform(get("/api/agendamentos?data=2026-13-45"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.data").value("data inválida; use o formato yyyy-MM-dd"));
    }

    @Test
    void dataHoraEmFormatoErradoNoCorpoDeveApontarOCampo() throws Exception {
        mockMvc.perform(post("/api/agendamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":1,\"medicoId\":1,\"dataHora\":\"01/12/2026 09:00\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dataHora")
                        .value("data e hora inválidas; use o formato yyyy-MM-ddTHH:mm:ss"));
    }

    @Test
    void enumInexistenteNoCorpoDeveListarOsValoresAceitos() throws Exception {
        mockMvc.perform(post("/api/convenios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"X\",\"registroAns\":\"123456\",\"tipo\":\"FAMILIAR\",\"inicioVigencia\":\"2026-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tipo").value(containsString("EMPRESARIAL")));
    }

    @Test
    void rotaInexistenteDeveRetornar404NoPadraoDaApi() throws Exception {
        mockMvc.perform(get("/api/rota-que-nao-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Rota não encontrada: GET /api/rota-que-nao-existe"));
    }

    @Test
    void metodoNaoSuportadoDeveRetornar405NoPadraoDaApi() throws Exception {
        mockMvc.perform(delete("/api/medicos/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.detail").value(containsString("O método DELETE não é aceito nesta rota")));
    }

    @Test
    void contentTypeErradoDeveRetornar415NoPadraoDaApi() throws Exception {
        mockMvc.perform(post("/api/especialidades")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Cardiologia"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.detail").value(containsString("Envie o corpo como application/json")));
    }

    @Test
    void jsonMalformadoDeveRetornar400() throws Exception {
        mockMvc.perform(post("/api/especialidades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Corpo da requisição inválido: confira se o JSON está bem formado."));
    }
}
