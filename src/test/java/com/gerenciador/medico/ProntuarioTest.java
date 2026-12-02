package com.gerenciador.medico;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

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
import com.gerenciador.medico.model.Agendamento;
import com.gerenciador.medico.repository.AgendamentoRepository;
import com.gerenciador.medico.repository.MedicoRepository;
import com.gerenciador.medico.repository.PacienteRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProntuarioTest {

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

    private long pacienteId;

    @BeforeEach
    void criarPaciente() throws Exception {
        pacienteId = criar("/api/pacientes", """
                {"nome":"João Silva","cpf":"52998224725","dataNascimento":"1990-05-20"}
                """);
    }

    @Test
    void pacienteNovoJaGanhaProntuarioVazio() throws Exception {
        mockMvc.perform(get("/api/pacientes/" + pacienteId + "/prontuario"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pacienteNome").value("João Silva"))
                .andExpect(jsonPath("$.tipoSanguineo").value(nullValue()))
                .andExpect(jsonPath("$.historico").isEmpty());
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
    void patchSoAlteraOsCamposEnviados() throws Exception {
        mockMvc.perform(put("/api/pacientes/" + pacienteId + "/prontuario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipoSanguineo":"B_POSITIVO","alergias":"Dipirona","medicamentosEmUso":"Losartana 50mg"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/pacientes/" + pacienteId + "/prontuario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alergias\":\"Penicilina\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alergias").value("Penicilina"))
                .andExpect(jsonPath("$.tipoSanguineo").value("B_POSITIVO"))
                .andExpect(jsonPath("$.medicamentosEmUso").value("Losartana 50mg"));
    }

    @Test
    void patchComTextoVazioApagaSoAqueleCampo() throws Exception {
        mockMvc.perform(put("/api/pacientes/" + pacienteId + "/prontuario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alergias\":\"Dipirona\",\"observacoes\":\"Paciente ansioso\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/pacientes/" + pacienteId + "/prontuario")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observacoes\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.observacoes").value(nullValue()))
                .andExpect(jsonPath("$.alergias").value("Dipirona"));
    }

    @Test
    void historicoMostraAsConsultasComOsExames() throws Exception {
        long consultaId = registrarConsulta();
        criar("/api/exames", "{\"consultaId\":%d,\"nome\":\"Hemograma completo\"}".formatted(consultaId));
        criar("/api/exames", "{\"consultaId\":%d,\"nome\":\"Ferritina\"}".formatted(consultaId));

        mockMvc.perform(get("/api/pacientes/" + pacienteId + "/prontuario"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.historico.length()").value(1))
                .andExpect(jsonPath("$.historico[0].consultaId").value(consultaId))
                .andExpect(jsonPath("$.historico[0].diagnostico").value("Suspeita de anemia"))
                .andExpect(jsonPath("$.historico[0].medicoNome").value("Dra. Ana Souza"))
                .andExpect(jsonPath("$.historico[0].especialidade").value("Clínica Geral"))
                .andExpect(jsonPath("$.historico[0].exames.length()").value(2))
                .andExpect(jsonPath("$.historico[0].exames[0].nome").value("Hemograma completo"))
                .andExpect(jsonPath("$.historico[0].exames[0].status").value("SOLICITADO"));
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

    private long registrarConsulta() throws Exception {
        long especialidadeId = criar("/api/especialidades", "{\"nome\":\"Clínica Geral\"}");
        long medicoId = criar("/api/medicos", """
                {"nome":"Dra. Ana Souza","crm":"123456","crmUf":"SP",
                 "email":"ana.souza@exemplo.com","especialidadeId":%d}
                """.formatted(especialidadeId));

        // A API não deixa agendar no passado, então salvamos direto pelo repository
        // um agendamento de 1 hora atrás. Assim já dá para registrar a consulta.
        Agendamento agendamento = agendamentoRepository.save(new Agendamento(
                pacienteRepository.getReferenceById(pacienteId),
                medicoRepository.getReferenceById(medicoId),
                LocalDateTime.now().minusHours(1),
                null));

        return criar("/api/consultas", """
                {"agendamentoId":%d,"queixaPrincipal":"Cansaço","diagnostico":"Suspeita de anemia"}
                """.formatted(agendamento.getId()));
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
