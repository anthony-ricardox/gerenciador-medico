package com.gerenciador.medico;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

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
class InativacaoComAgendamentosTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long medicoId;
    private long pacienteId;

    @BeforeEach
    void criarMedicoEPaciente() throws Exception {
        long especialidadeId = criar("/api/especialidades", "{\"nome\":\"Clínica Geral\"}");
        medicoId = criar("/api/medicos", """
                {"nome":"Dra. Ana Souza","crm":"123456","crmUf":"SP",
                 "email":"ana.souza@exemplo.com","especialidadeId":%d}
                """.formatted(especialidadeId));
        pacienteId = criar("/api/pacientes", """
                {"nome":"João Silva","cpf":"52998224725","dataNascimento":"1990-05-20"}
                """);
    }

    @Test
    void naoDeveInativarMedicoComAgendamentoFuturo() throws Exception {
        long agendamentoId = agendarParaProximaSegunda();

        mockMvc.perform(patch("/api/medicos/" + medicoId + "/inativar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "Não é possível inativar o médico Dra. Ana Souza: existem 1 agendamento(s) futuro(s). Cancele-os antes."));

        cancelar(agendamentoId);

        mockMvc.perform(patch("/api/medicos/" + medicoId + "/inativar"))
                .andExpect(status().isNoContent());
    }

    @Test
    void naoDeveInativarPacienteComAgendamentoFuturo() throws Exception {
        long agendamentoId = agendarParaProximaSegunda();

        mockMvc.perform(patch("/api/pacientes/" + pacienteId + "/inativar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "Não é possível inativar o paciente João Silva: existem 1 agendamento(s) futuro(s). Cancele-os antes."));

        cancelar(agendamentoId);

        mockMvc.perform(patch("/api/pacientes/" + pacienteId + "/inativar"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deveInativarQuandoNaoHaAgendamentos() throws Exception {
        mockMvc.perform(patch("/api/medicos/" + medicoId + "/inativar"))
                .andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/pacientes/" + pacienteId + "/inativar"))
                .andExpect(status().isNoContent());
    }

    private long agendarParaProximaSegunda() throws Exception {
        LocalDate segunda = LocalDate.now().plusDays(2).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        return criar("/api/agendamentos", """
                {"pacienteId":%d,"medicoId":%d,"dataHora":"%s"}
                """.formatted(pacienteId, medicoId, segunda.atTime(9, 0)));
    }

    private void cancelar(long agendamentoId) throws Exception {
        mockMvc.perform(patch("/api/agendamentos/" + agendamentoId + "/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Teste\"}"))
                .andExpect(status().isNoContent());
    }

    private long criar(String url, String corpo) throws Exception {
        String resposta = mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asLong();
    }
}
