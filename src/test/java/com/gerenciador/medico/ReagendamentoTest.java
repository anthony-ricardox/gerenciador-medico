package com.gerenciador.medico;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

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
import com.gerenciador.medico.model.Agendamento;
import com.gerenciador.medico.repository.AgendamentoRepository;
import com.gerenciador.medico.repository.MedicoRepository;
import com.gerenciador.medico.repository.PacienteRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReagendamentoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AgendamentoRepository agendamentoRepository;

    @Autowired
    private MedicoRepository medicoRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    private final LocalDate segunda = LocalDate.now().plusDays(2).with(TemporalAdjusters.next(DayOfWeek.MONDAY));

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
    void deveReagendarEVoltarParaAgendado() throws Exception {
        long id = agendar(pacienteId, segunda.atTime(9, 0));
        mockMvc.perform(patch("/api/agendamentos/" + id + "/confirmar"))
                .andExpect(status().isNoContent());

        reagendar(id, segunda.atTime(10, 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataHora").value(segunda.atTime(10, 0).toString() + ":00"))
                .andExpect(jsonPath("$.status").value("AGENDADO"));
    }

    @Test
    void naoPodeReagendarParaHorarioOcupadoDoMedico() throws Exception {
        long outroPaciente = criar("/api/pacientes", """
                {"nome":"Maria Lima","cpf":"11144477735","dataNascimento":"1985-01-10"}
                """);
        agendar(outroPaciente, segunda.atTime(10, 0));
        long id = agendar(pacienteId, segunda.atTime(9, 0));

        reagendar(id, segunda.atTime(10, 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("O médico já possui um agendamento neste horário"));
    }

    @Test
    void naoPodeReagendarParaOMesmoHorario() throws Exception {
        long id = agendar(pacienteId, segunda.atTime(9, 0));

        reagendar(id, segunda.atTime(9, 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("O novo horário é igual ao horário atual do agendamento"));
    }

    @Test
    void naoPodeReagendarAgendamentoCancelado() throws Exception {
        long id = agendar(pacienteId, segunda.atTime(9, 0));
        mockMvc.perform(patch("/api/agendamentos/" + id + "/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Teste\"}"))
                .andExpect(status().isNoContent());

        reagendar(id, segunda.atTime(10, 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Não é possível reagendar um agendamento com status CANCELADO"));
    }

    @Test
    void novoHorarioSegueAsRegrasDaClinica() throws Exception {
        long id = agendar(pacienteId, segunda.atTime(9, 0));

        reagendar(id, segunda.minusDays(1).atTime(10, 0)) // domingo
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A clínica não funciona aos domingos"));
    }

    @Test
    void naoPodeReagendarComMenosDe24Horas() throws Exception {
        // a API não deixa criar um agendamento para daqui a 2 horas fora do horário da clínica,
        // então salvamos direto pelo repository
        Agendamento emCimaDaHora = agendamentoRepository.save(new Agendamento(
                pacienteRepository.getReferenceById(pacienteId),
                medicoRepository.getReferenceById(medicoId),
                LocalDateTime.now().plusHours(2).truncatedTo(ChronoUnit.HOURS),
                null));

        reagendar(emCimaDaHora.getId(), segunda.atTime(10, 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "O reagendamento precisa ser feito com pelo menos 24 horas de antecedência"));
    }

    @Test
    void reagendarSemDataDeveRetornar400() throws Exception {
        long id = agendar(pacienteId, segunda.atTime(9, 0));

        mockMvc.perform(patch("/api/agendamentos/" + id + "/reagendar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dataHora").value("é obrigatório"));
    }

    private ResultActions reagendar(long id, LocalDateTime novaDataHora) throws Exception {
        return mockMvc.perform(patch("/api/agendamentos/" + id + "/reagendar")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"dataHora\":\"" + novaDataHora + "\"}"));
    }

    private long agendar(long paciente, LocalDateTime dataHora) throws Exception {
        return criar("/api/agendamentos", """
                {"pacienteId":%d,"medicoId":%d,"dataHora":"%s"}
                """.formatted(paciente, medicoId, dataHora));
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
