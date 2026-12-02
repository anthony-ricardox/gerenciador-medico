package com.gerenciador.medico;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import com.gerenciador.medico.dto.AgendamentoRequest;
import com.gerenciador.medico.dto.ConsultaRequest;
import com.gerenciador.medico.dto.EspecialidadeRequest;
import com.gerenciador.medico.dto.ExameRequest;
import com.gerenciador.medico.dto.MedicoRequest;
import com.gerenciador.medico.dto.PacienteRequest;
import com.gerenciador.medico.exception.RegraDeNegocioException;
import com.gerenciador.medico.model.Agendamento;
import com.gerenciador.medico.repository.AgendamentoRepository;
import com.gerenciador.medico.repository.MedicoRepository;
import com.gerenciador.medico.repository.PacienteRepository;
import com.gerenciador.medico.service.AgendamentoService;
import com.gerenciador.medico.service.ConsultaService;
import com.gerenciador.medico.service.EspecialidadeService;
import com.gerenciador.medico.service.ExameService;
import com.gerenciador.medico.service.MedicoService;
import com.gerenciador.medico.service.PacienteService;

// Simula vários cliques ao mesmo tempo. Cada pedido roda na sua própria thread e na sua
// própria transação, como aconteceria com usuários de verdade.
// Este teste NÃO usa @Transactional (as threads precisam enxergar os dados gravados),
// então ele apaga no fim tudo o que criou.
@SpringBootTest
@ActiveProfiles("test")
class ConcorrenciaTest {

    private static final int PEDIDOS = 10;

    @Autowired
    private EspecialidadeService especialidadeService;
    @Autowired
    private MedicoService medicoService;
    @Autowired
    private PacienteService pacienteService;
    @Autowired
    private AgendamentoService agendamentoService;
    @Autowired
    private ConsultaService consultaService;
    @Autowired
    private ExameService exameService;
    @Autowired
    private AgendamentoRepository agendamentoRepository;
    @Autowired
    private PacienteRepository pacienteRepository;
    @Autowired
    private MedicoRepository medicoRepository;
    @Autowired
    private TransactionTemplate transacao;
    @Autowired
    private JdbcTemplate jdbc;

    private final LocalDateTime segundaAs10 =
            LocalDate.now().plusDays(2).with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atTime(10, 0);

    private Long especialidadeId;
    private Long medico1;
    private Long medico2;
    private Long pacienteId;

    @BeforeEach
    void criarDados() {
        especialidadeId = especialidadeService.criar(new EspecialidadeRequest("Teste de Concorrência", null)).id();
        medico1 = medicoService.criar(new MedicoRequest("Dr. Um", "900001", "SP",
                "um@concorrencia.example.com", null, especialidadeId)).id();
        medico2 = medicoService.criar(new MedicoRequest("Dr. Dois", "900002", "SP",
                "dois@concorrencia.example.com", null, especialidadeId)).id();
        pacienteId = pacienteService.criar(new PacienteRequest("Paciente Concorrência", "98765432100",
                LocalDate.of(1990, 1, 1), null, null, null, null)).id();
    }

    @AfterEach
    void apagarDados() {
        jdbc.update("""
                delete from exame where consulta_id in (
                    select c.id from consulta c join agendamento a on a.id = c.agendamento_id
                    where a.paciente_id = ?)""", pacienteId);
        jdbc.update("delete from consulta where agendamento_id in (select id from agendamento where paciente_id = ?)",
                pacienteId);
        jdbc.update("delete from agendamento where paciente_id = ?", pacienteId);
        jdbc.update("delete from prontuario where paciente_id = ?", pacienteId);
        jdbc.update("delete from paciente where id = ?", pacienteId);
        jdbc.update("delete from medico where especialidade_id = ?", especialidadeId);
        jdbc.update("delete from especialidade where id = ?", especialidadeId);
    }

    @Test
    void mesmoExameNaMesmaConsultaAoMesmoTempoCriaSoUm() throws Exception {
        long consultaId = registrarConsultaPassada();

        Map<String, Integer> respostas = disparar(vez ->
                exameService.solicitar(new ExameRequest(consultaId, "Hemograma completo", null)));

        assertThat(respostas).isEqualTo(Map.of("criado", 1, "recusado", PEDIDOS - 1));
        assertThat(contar("select count(*) from exame where consulta_id = ?", consultaId)).isEqualTo(1);
    }

    @Test
    void mesmoMedicoEHorarioAoMesmoTempoCriaSoUm() throws Exception {
        Map<String, Integer> respostas = disparar(vez ->
                agendamentoService.criar(new AgendamentoRequest(pacienteId, medico1, segundaAs10, null)));

        assertThat(respostas).isEqualTo(Map.of("criado", 1, "recusado", PEDIDOS - 1));
        assertThat(contar("select count(*) from agendamento where medico_id = ?", medico1)).isEqualTo(1);
    }

    @Test
    void mesmoPacienteComDoisMedicosNoMesmoHorarioSoMarcaUm() throws Exception {
        // metade dos pedidos vai para cada médico: só a trava do PACIENTE impede o horário duplicado
        Map<String, Integer> respostas = disparar(vez ->
                agendamentoService.criar(new AgendamentoRequest(
                        pacienteId, vez % 2 == 0 ? medico1 : medico2, segundaAs10, null)));

        assertThat(respostas).isEqualTo(Map.of("criado", 1, "recusado", PEDIDOS - 1));
        assertThat(contar("select count(*) from agendamento where paciente_id = ?", pacienteId)).isEqualTo(1);
    }

    private interface Pedido {
        void executar(int vez);
    }

    // Prepara as threads, solta todas juntas e conta quantas criaram e quantas foram recusadas (409)
    private Map<String, Integer> disparar(Pedido pedido) throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(PEDIDOS);
        CountDownLatch largada = new CountDownLatch(1);
        AtomicInteger contador = new AtomicInteger();
        try {
            List<Future<String>> resultados = new ArrayList<>();
            for (int i = 0; i < PEDIDOS; i++) {
                resultados.add(threads.submit(() -> {
                    int vez = contador.getAndIncrement();
                    largada.await(); // todas esperam aqui...
                    try {
                        pedido.executar(vez);
                        return "criado";
                    } catch (RegraDeNegocioException recusado) {
                        return "recusado";
                    }
                }));
            }
            largada.countDown(); // ...e saem juntas

            Map<String, Integer> contagem = new TreeMap<>();
            for (Future<String> resultado : resultados) {
                contagem.merge(resultado.get(30, TimeUnit.SECONDS), 1, Integer::sum);
            }
            return contagem;
        } finally {
            threads.shutdownNow();
        }
    }

    // A API não deixa agendar no passado, então o agendamento é salvo direto pelo repository
    private long registrarConsultaPassada() {
        return transacao.execute(status -> {
            Agendamento agendamento = agendamentoRepository.save(new Agendamento(
                    pacienteRepository.getReferenceById(pacienteId),
                    medicoRepository.getReferenceById(medico1),
                    LocalDateTime.now().minusHours(1),
                    null));
            return consultaService.registrar(new ConsultaRequest(
                    agendamento.getId(), "Cansaço", "Suspeita de anemia", null, null)).id();
        });
    }

    private long contar(String sql, Object parametro) {
        return jdbc.queryForObject(sql, Long.class, parametro);
    }
}
