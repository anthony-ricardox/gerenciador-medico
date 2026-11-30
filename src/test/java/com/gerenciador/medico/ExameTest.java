package com.gerenciador.medico;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
class ExameTest {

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
    private long consultaId;

    @BeforeEach
    void criarConsulta() throws Exception {
        long especialidadeId = criar("/api/especialidades", "{\"nome\":\"Clínica Geral\"}");
        long medicoId = criar("/api/medicos", """
                {"nome":"Dra. Ana Souza","crm":"123456","crmUf":"SP",
                 "email":"ana.souza@exemplo.com","especialidadeId":%d}
                """.formatted(especialidadeId));
        pacienteId = criar("/api/pacientes", """
                {"nome":"João Silva","cpf":"52998224725","dataNascimento":"1990-05-20"}
                """);

        // A API não deixa agendar no passado, então salvamos direto pelo repository
        // um agendamento de 1 hora atrás. Assim já dá para registrar a consulta.
        Agendamento agendamento = agendamentoRepository.save(new Agendamento(
                pacienteRepository.getReferenceById(pacienteId),
                medicoRepository.getReferenceById(medicoId),
                LocalDateTime.now().minusHours(1),
                null));

        consultaId = criar("/api/consultas", """
                {"agendamentoId":%d,"queixaPrincipal":"Cansaço","diagnostico":"Suspeita de anemia"}
                """.formatted(agendamento.getId()));
    }

    @Test
    void deveSolicitarExame() throws Exception {
        mockMvc.perform(post("/api/exames")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"consultaId":%d,"nome":"Hemograma completo","observacao":"Jejum de 8 horas"}
                        """.formatted(consultaId)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("SOLICITADO"))
                .andExpect(jsonPath("$.pacienteNome").value("João Silva"))
                .andExpect(jsonPath("$.medicoNome").value("Dra. Ana Souza"));
    }

    @Test
    void naoDeveSolicitarOMesmoExameDuasVezes() throws Exception {
        solicitar("Hemograma completo");

        mockMvc.perform(post("/api/exames")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"consultaId\":%d,\"nome\":\"hemograma completo\"}".formatted(consultaId)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveRetornar404QuandoAConsultaNaoExiste() throws Exception {
        mockMvc.perform(post("/api/exames")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"consultaId\":999999,\"nome\":\"Hemograma completo\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Consulta não encontrada: 999999"));
    }

    @Test
    void deveRegistrarResultado() throws Exception {
        long exameId = solicitar("Hemograma completo");

        registrarResultado(exameId, LocalDate.now())
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/exames/" + exameId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REALIZADO"))
                .andExpect(jsonPath("$.resultado").value("Valores dentro da normalidade"));
    }

    @Test
    void naoDeveAceitarResultadoComDataNoFuturo() throws Exception {
        long exameId = solicitar("Hemograma completo");

        registrarResultado(exameId, LocalDate.now().plusDays(1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dataRealizacao").value("não pode estar no futuro"));
    }

    @Test
    void naoDeveCancelarExameJaRealizado() throws Exception {
        long exameId = solicitar("Hemograma completo");
        registrarResultado(exameId, LocalDate.now());

        cancelar(exameId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Não é possível cancelar um exame com status REALIZADO"));
    }

    @Test
    void deveCancelarEFiltrarPorStatus() throws Exception {
        long hemograma = solicitar("Hemograma completo");
        solicitar("Raio-X de tórax");

        cancelar(hemograma)
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/exames?pacienteId=" + pacienteId + "&status=CANCELADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Hemograma completo"))
                .andExpect(jsonPath("$.content[0].motivoCancelamento").value("Paciente desistiu"));

        mockMvc.perform(get("/api/exames?consultaId=" + consultaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    private long solicitar(String nome) throws Exception {
        return criar("/api/exames", "{\"consultaId\":%d,\"nome\":\"%s\"}".formatted(consultaId, nome));
    }

    private ResultActions registrarResultado(long exameId, LocalDate data) throws Exception {
        return mockMvc.perform(patch("/api/exames/" + exameId + "/resultado")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"resultado":"Valores dentro da normalidade","dataRealizacao":"%s"}
                        """.formatted(data)));
    }

    private ResultActions cancelar(long exameId) throws Exception {
        return mockMvc.perform(patch("/api/exames/" + exameId + "/cancelar")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"motivo\":\"Paciente desistiu\"}"));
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