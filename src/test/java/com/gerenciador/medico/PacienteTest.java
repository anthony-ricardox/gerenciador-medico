package com.gerenciador.medico;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PacienteTest {

    private static final String CPF = "52998224725";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void recemNascidoPodeSerCadastrado() throws Exception {
        enviar(post("/api/pacientes"), paciente(LocalDate.now().toString(), null, null, null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idade").value(0));
    }

    @Test
    void nascimentoHaMaisDe130AnosDeveSerRecusado() throws Exception {
        enviar(post("/api/pacientes"), paciente("1800-01-01", null, null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dataNascimento").value("não pode ser de mais de 130 anos atrás"));
    }

    @Test
    void nascimentoNoFuturoDeveSerRecusado() throws Exception {
        enviar(post("/api/pacientes"), paciente(LocalDate.now().plusDays(1).toString(), null, null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dataNascimento").value("não pode ser uma data no futuro"));
    }

    @Test
    void telefoneComLetrasDeveSerRecusado() throws Exception {
        enviar(post("/api/pacientes"), """
                {"nome":"João Silva","cpf":"%s","dataNascimento":"1990-05-20","telefone":"abc"}
                """.formatted(CPF))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.telefone").exists());
    }

    @Test
    void telefoneFormatadoDeveSerAceito() throws Exception {
        enviar(post("/api/pacientes"), """
                {"nome":"João Silva","cpf":"%s","dataNascimento":"1990-05-20","telefone":"(11) 98765-4321"}
                """.formatted(CPF))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.telefone").value("(11) 98765-4321"));
    }

    @Test
    void convenioSemCarteirinhaDeveRetornar400() throws Exception {
        long convenioId = criarConvenio("Saúde Mais", "412345");

        enviar(post("/api/pacientes"), paciente("1990-05-20", convenioId, null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.numeroCarteirinha").value("é obrigatório quando o convênio é informado"));
    }

    @Test
    void carteirinhaSemConvenioDeveRetornar400() throws Exception {
        enviar(post("/api/pacientes"), paciente("1990-05-20", null, "ABC-123", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.convenioId").value("é obrigatório quando a carteirinha é informada"));
    }

    @Test
    void pacienteComConvenioQueVenceuContinuaEditavel() throws Exception {
        long convenioId = criarConvenio("Saúde Mais", "412345");
        long pacienteId = criar("/api/pacientes", paciente("1990-05-20", convenioId, "SM-1", null));

        // o convênio deixa de valer depois que o paciente já estava vinculado
        mockMvc.perform(patch("/api/convenios/" + convenioId + "/inativar"))
                .andExpect(status().isNoContent());

        // trocar só o telefone, mantendo o mesmo convênio, tem que funcionar
        enviar(put("/api/pacientes/" + pacienteId), paciente("1990-05-20", convenioId, "SM-1", "11987654321"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telefone").value("11987654321"))
                .andExpect(jsonPath("$.convenio.id").value(convenioId));
    }

    @Test
    void naoPodeEntrarEmConvenioQueNaoEstaVigente() throws Exception {
        long convenioId = criarConvenio("Saúde Mais", "412345");
        mockMvc.perform(patch("/api/convenios/" + convenioId + "/inativar"))
                .andExpect(status().isNoContent());
        long pacienteId = criar("/api/pacientes", paciente("1990-05-20", null, null, null));

        enviar(put("/api/pacientes/" + pacienteId), paciente("1990-05-20", convenioId, "SM-1", null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("O convênio Saúde Mais não está vigente"));
    }

    @Test
    void listagemFiltraPorAtivo() throws Exception {
        long ativo = criar("/api/pacientes", """
                {"nome":"Paciente Ativo","cpf":"52998224725","dataNascimento":"1990-05-20"}
                """);
        long inativo = criar("/api/pacientes", """
                {"nome":"Paciente Inativo","cpf":"11144477735","dataNascimento":"1990-05-20"}
                """);
        mockMvc.perform(patch("/api/pacientes/" + inativo + "/inativar"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/pacientes?nome=Paciente&ativo=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(ativo));

        mockMvc.perform(get("/api/pacientes?nome=Paciente&ativo=false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(inativo));

        mockMvc.perform(get("/api/pacientes?nome=Paciente"))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    private String paciente(String nascimento, Long convenioId, String carteirinha, String telefone) {
        return """
                {"nome":"João Silva","cpf":"%s","dataNascimento":"%s",
                 "convenioId":%s,"numeroCarteirinha":%s,"telefone":%s}
                """.formatted(CPF, nascimento, convenioId, json(carteirinha), json(telefone));
    }

    private String json(String texto) {
        return texto == null ? "null" : "\"" + texto + "\"";
    }

    private long criarConvenio(String nome, String registroAns) throws Exception {
        return criar("/api/convenios", """
                {"nome":"%s","registroAns":"%s","tipo":"INDIVIDUAL","inicioVigencia":"2024-01-01"}
                """.formatted(nome, registroAns));
    }

    private ResultActions enviar(MockHttpServletRequestBuilder requisicao, String corpo) throws Exception {
        return mockMvc.perform(requisicao.contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private long criar(String url, String corpo) throws Exception {
        String resposta = enviar(post(url), corpo)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asLong();
    }
}
