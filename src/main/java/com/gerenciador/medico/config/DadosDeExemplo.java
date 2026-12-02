package com.gerenciador.medico.config;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.gerenciador.medico.dto.AgendamentoRequest;
import com.gerenciador.medico.dto.ConsultaRequest;
import com.gerenciador.medico.dto.ConvenioRequest;
import com.gerenciador.medico.dto.EspecialidadeRequest;
import com.gerenciador.medico.dto.ExameRequest;
import com.gerenciador.medico.dto.MedicoRequest;
import com.gerenciador.medico.dto.PacienteRequest;
import com.gerenciador.medico.dto.ProntuarioRequest;
import com.gerenciador.medico.dto.ResultadoExameRequest;
import com.gerenciador.medico.model.Agendamento;
import com.gerenciador.medico.model.TipoConvenio;
import com.gerenciador.medico.model.TipoSanguineo;
import com.gerenciador.medico.repository.AgendamentoRepository;
import com.gerenciador.medico.repository.ConvenioRepository;
import com.gerenciador.medico.repository.EspecialidadeRepository;
import com.gerenciador.medico.repository.MedicoRepository;
import com.gerenciador.medico.repository.PacienteRepository;
import com.gerenciador.medico.service.AgendamentoService;
import com.gerenciador.medico.service.ConsultaService;
import com.gerenciador.medico.service.ConvenioService;
import com.gerenciador.medico.service.EspecialidadeService;
import com.gerenciador.medico.service.ExameService;
import com.gerenciador.medico.service.MedicoService;
import com.gerenciador.medico.service.PacienteService;
import com.gerenciador.medico.service.ProntuarioService;

// Carrega dados de exemplo quando a aplicação sobe, para a API não começar vazia.
// - Só roda com app.dados-de-exemplo=true (nos testes fica false).
// - Só carrega UMA vez: se a paciente Maria Oliveira (CPF_MARCADOR) já existe, não faz nada.
// - Usa os services, então os dados passam pelas mesmas regras da API.
// - Roda tudo numa transação só: se algo falhar, nada fica pela metade e a aplicação sobe normalmente.
@Component
@ConditionalOnProperty(name = "app.dados-de-exemplo", havingValue = "true")
public class DadosDeExemplo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDeExemplo.class);

    static final String CPF_MARCADOR = "12345678062";

    private final EspecialidadeRepository especialidadeRepository;
    private final ConvenioRepository convenioRepository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final EspecialidadeService especialidadeService;
    private final ConvenioService convenioService;
    private final MedicoService medicoService;
    private final PacienteService pacienteService;
    private final ProntuarioService prontuarioService;
    private final AgendamentoService agendamentoService;
    private final ConsultaService consultaService;
    private final ExameService exameService;
    private final TransactionTemplate transacao;

    public DadosDeExemplo(EspecialidadeRepository especialidadeRepository, ConvenioRepository convenioRepository,
                          PacienteRepository pacienteRepository, MedicoRepository medicoRepository,
                          AgendamentoRepository agendamentoRepository, EspecialidadeService especialidadeService,
                          ConvenioService convenioService, MedicoService medicoService,
                          PacienteService pacienteService, ProntuarioService prontuarioService,
                          AgendamentoService agendamentoService, ConsultaService consultaService,
                          ExameService exameService, TransactionTemplate transacao) {
        this.especialidadeRepository = especialidadeRepository;
        this.convenioRepository = convenioRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.especialidadeService = especialidadeService;
        this.convenioService = convenioService;
        this.medicoService = medicoService;
        this.pacienteService = pacienteService;
        this.prontuarioService = prontuarioService;
        this.agendamentoService = agendamentoService;
        this.consultaService = consultaService;
        this.exameService = exameService;
        this.transacao = transacao;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (pacienteRepository.existsByCpf(CPF_MARCADOR)) {
            log.info("Dados de exemplo já estão no banco; nada a carregar.");
            return;
        }
        try {
            transacao.executeWithoutResult(status -> carregar());
            log.info("Dados de exemplo carregados: 5 especialidades, 5 convênios, 5 médicos, 6 pacientes, "
                    + "agendamentos, consultas, exames e prontuários.");
        } catch (RuntimeException erro) {
            log.warn("Não foi possível carregar os dados de exemplo (nada foi gravado): {}", erro.getMessage());
        }
    }

    private void carregar() {
        // ---------- Especialidades ----------
        Long clinicaGeral = especialidade("Clínica Geral", "Atendimento geral, check-ups e encaminhamentos");
        Long cardiologia = especialidade("Cardiologia", "Coração e sistema circulatório");
        Long pediatria = especialidade("Pediatria", "Saúde de bebês, crianças e adolescentes");
        Long dermatologia = especialidade("Dermatologia", "Pele, cabelos e unhas");
        Long ortopedia = especialidade("Ortopedia", "Ossos, músculos e articulações");

        // ---------- Convênios ----------
        LocalDate inicio = LocalDate.of(2024, 1, 1);
        Long saudeMais = convenio("Saúde Mais", "412345", TipoConvenio.INDIVIDUAL, "0800 000 1001", inicio);
        Long vidaPlena = convenio("Vida Plena", "398765", TipoConvenio.EMPRESARIAL, "(11) 3000-1002", inicio);
        Long bemEstar = convenio("Bem Estar", "376543", TipoConvenio.COLETIVO_POR_ADESAO, "(21) 3000-1003", inicio);
        Long cuidarSaude = convenio("Cuidar Saúde", "354321", TipoConvenio.INDIVIDUAL, "(31) 3000-1004", inicio);
        Long previna = convenio("Previna", "332109", TipoConvenio.EMPRESARIAL, "(41) 3000-1005", LocalDate.of(2022, 1, 1));

        // ---------- Médicos ----------
        Long drAna = medico("Dra. Ana Beatriz Costa", "245001", "SP", "ana.costa", "(11) 98888-1001", clinicaGeral);
        Long drCarlos = medico("Dr. Carlos Eduardo Lima", "245002", "SP", "carlos.lima", "(11) 98888-1002", cardiologia);
        Long draFernanda = medico("Dra. Fernanda Rocha", "245003", "RJ", "fernanda.rocha", "(21) 98888-1003", pediatria);
        Long drRafael = medico("Dr. Rafael Almeida", "245004", "MG", "rafael.almeida", "(31) 98888-1004", dermatologia);
        Long draJuliana = medico("Dra. Juliana Martins", "245005", "SP", "juliana.martins", "(11) 98888-1005", ortopedia);

        // ---------- Pacientes (o prontuário vazio é aberto automaticamente) ----------
        Long maria = paciente("Maria Oliveira", CPF_MARCADOR, LocalDate.of(1985, 3, 12),
                "maria.oliveira", "(11) 97777-2001", saudeMais, "SM-000123");
        Long joao = paciente("João Pedro Santos", "23456789173", LocalDate.of(1992, 7, 25),
                "joao.santos", "(11) 97777-2002", vidaPlena, "VP-004567");
        Long lucas = paciente("Lucas Ferreira", "34567891228", LocalDate.of(2019, 10, 2),
                null, "(21) 97777-2003", bemEstar, "BE-008910");
        Long patricia = paciente("Patrícia Gomes", "45678912364", LocalDate.of(1978, 11, 30),
                "patricia.gomes", "(31) 97777-2004", null, null); // particular
        Long roberto = paciente("Roberto Carvalho", "56789123482", LocalDate.of(1950, 5, 8),
                "roberto.carvalho", "(41) 97777-2005", previna, "PV-001112");
        Long helena = paciente("Helena Souza", "67891234582", LocalDate.now().minusDays(20), // recém-nascida
                null, "(11) 97777-2006", cuidarSaude, "CS-001314");

        // O convênio Previna venceu DEPOIS que o Roberto entrou: ele continua vinculado
        // (e editável), mas nenhum paciente novo consegue entrar nesse convênio.
        convenioRepository.findById(previna).orElseThrow().setFimVigencia(LocalDate.now().minusMonths(1));

        // ---------- Prontuários ----------
        prontuarioService.atualizar(maria, new ProntuarioRequest(TipoSanguineo.A_POSITIVO,
                "Dipirona", null, null, null));
        prontuarioService.atualizar(lucas, new ProntuarioRequest(TipoSanguineo.B_POSITIVO,
                "Amendoim", null, null, "Vacinação em dia"));
        prontuarioService.atualizar(roberto, new ProntuarioRequest(TipoSanguineo.O_NEGATIVO,
                null, "Hipertensão; Diabetes tipo 2", "Losartana 50mg; Metformina 850mg",
                "Acompanhamento cardiológico semestral"));
        prontuarioService.atualizar(patricia, new ProntuarioRequest(TipoSanguineo.AB_POSITIVO,
                null, null, null, null));

        // ---------- Histórico: consultas que já aconteceram ----------
        Long consultaRoberto = consultaPassada(roberto, drCarlos, diaUtilAtras(20).atTime(9, 0),
                "Cansaço e falta de ar ao subir escadas", "Hipertensão arterial descompensada",
                "Losartana 100mg por dia");
        long eletro = exameService.solicitar(new ExameRequest(consultaRoberto, "Eletrocardiograma", null)).id();
        exameService.registrarResultado(eletro, new ResultadoExameRequest(
                "Ritmo sinusal, sem alterações significativas", LocalDate.now()));
        exameService.solicitar(new ExameRequest(consultaRoberto, "Ecocardiograma", "Trazer no retorno"));

        Long consultaMaria = consultaPassada(maria, drAna, diaUtilAtras(10).atTime(10, 0),
                "Dor de garganta e febre há 3 dias", "Faringite bacteriana",
                "Amoxicilina 500mg de 8 em 8 horas por 7 dias");
        long hemograma = exameService.solicitar(new ExameRequest(consultaMaria, "Hemograma completo", null)).id();
        exameService.registrarResultado(hemograma, new ResultadoExameRequest(
                "Leucocitose leve; demais parâmetros normais", LocalDate.now()));
        long raioX = exameService.solicitar(new ExameRequest(consultaMaria, "Raio-X de tórax", null)).id();
        exameService.cancelar(raioX, "Melhora dos sintomas, exame não é mais necessário");

        consultaPassada(lucas, draFernanda, diaUtilAtras(5).atTime(14, 0),
                "Consulta de rotina", "Criança saudável, crescimento adequado para a idade", null);

        // o João faltou numa consulta
        Agendamento falta = agendamentoNoPassado(joao, drRafael, diaUtilAtras(3).atTime(15, 0));
        agendamentoService.registrarFalta(falta.getId());

        // ---------- Agenda: próximos dias ----------
        LocalDate segunda = LocalDate.now().plusDays(2).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        LocalDate terca = segunda.plusDays(1);
        LocalDate quarta = segunda.plusDays(2);
        LocalDate quinta = segunda.plusDays(3);

        long retornoMaria = agendar(maria, drAna, segunda.atTime(9, 0), "Retorno da faringite");
        agendamentoService.confirmar(retornoMaria);
        agendar(roberto, drCarlos, segunda.atTime(10, 0), "Trazer o ecocardiograma");
        long consultaLucas = agendar(lucas, draFernanda, terca.atTime(14, 0), null);
        agendamentoService.confirmar(consultaLucas);
        agendar(patricia, draJuliana, terca.atTime(9, 0), "Dor no joelho direito");
        long cancelado = agendar(joao, drRafael, quarta.atTime(11, 0), null);
        agendamentoService.cancelar(cancelado, "Paciente pediu para remarcar");
        agendar(joao, drRafael, quinta.atTime(11, 0), "Remarcado");
        agendar(helena, draFernanda, quarta.atTime(8, 0), "Primeira consulta da bebê");
    }

    // ---------- ajudantes ----------

    // reaproveita a especialidade se já existir uma com o mesmo nome
    private Long especialidade(String nome, String descricao) {
        return especialidadeRepository.findByNomeIgnoreCase(nome)
                .map(especialidade -> especialidade.getId())
                .orElseGet(() -> especialidadeService.criar(new EspecialidadeRequest(nome, descricao)).id());
    }

    // reaproveita o convênio se já existir um com o mesmo nome
    private Long convenio(String nome, String registroAns, TipoConvenio tipo, String telefone, LocalDate inicio) {
        return convenioRepository.findByNomeIgnoreCase(nome)
                .map(convenio -> convenio.getId())
                .orElseGet(() -> convenioService.criar(
                        new ConvenioRequest(nome, registroAns, tipo, telefone, inicio, null)).id());
    }

    private Long medico(String nome, String crm, String uf, String usuarioEmail, String telefone, Long especialidadeId) {
        return medicoService.criar(new MedicoRequest(nome, crm, uf,
                usuarioEmail + "@clinica.example.com", telefone, especialidadeId)).id();
    }

    private Long paciente(String nome, String cpf, LocalDate nascimento, String usuarioEmail, String telefone,
                          Long convenioId, String carteirinha) {
        String email = (usuarioEmail == null) ? null : usuarioEmail + "@email.example.com";
        return pacienteService.criar(new PacienteRequest(nome, cpf, nascimento, email, telefone,
                convenioId, carteirinha)).id();
    }

    private long agendar(Long pacienteId, Long medicoId, LocalDateTime dataHora, String observacao) {
        return agendamentoService.criar(new AgendamentoRequest(pacienteId, medicoId, dataHora, observacao)).id();
    }

    // A API não deixa agendar no passado, então o agendamento antigo é salvo direto pelo repository
    private Agendamento agendamentoNoPassado(Long pacienteId, Long medicoId, LocalDateTime dataHora) {
        return agendamentoRepository.save(new Agendamento(
                pacienteRepository.getReferenceById(pacienteId),
                medicoRepository.getReferenceById(medicoId),
                dataHora, null));
    }

    private Long consultaPassada(Long pacienteId, Long medicoId, LocalDateTime dataHora,
                                 String queixa, String diagnostico, String prescricao) {
        Agendamento agendamento = agendamentoNoPassado(pacienteId, medicoId, dataHora);
        return consultaService.registrar(new ConsultaRequest(
                agendamento.getId(), queixa, diagnostico, prescricao, null)).id();
    }

    // dia X dias atrás, pulando domingo (a clínica não abre)
    private LocalDate diaUtilAtras(int dias) {
        LocalDate dia = LocalDate.now().minusDays(dias);
        return dia.getDayOfWeek() == DayOfWeek.SUNDAY ? dia.minusDays(1) : dia;
    }
}
