package com.gerenciador.medico.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gerenciador.medico.dto.AgendamentoRequest;
import com.gerenciador.medico.dto.AgendamentoResponse;
import com.gerenciador.medico.exception.RecursoNaoEncontradoException;
import com.gerenciador.medico.exception.RegraDeNegocioException;
import com.gerenciador.medico.model.Agendamento;
import com.gerenciador.medico.model.Medico;
import com.gerenciador.medico.model.Paciente;
import com.gerenciador.medico.model.StatusAgendamento;
import com.gerenciador.medico.repository.AgendamentoRepository;
import com.gerenciador.medico.repository.MedicoRepository;
import com.gerenciador.medico.repository.PacienteRepository;

@Service
public class AgendamentoService {

    private static final int HORA_ABERTURA = 7;
    private static final int ULTIMO_HORARIO = 18;
    private static final int MINUTOS_MINIMOS_DE_ANTECEDENCIA = 30;

    private final AgendamentoRepository repository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;

    public AgendamentoService(AgendamentoRepository repository,
                              PacienteRepository pacienteRepository,
                              MedicoRepository medicoRepository) {
        this.repository = repository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
    }

    @Transactional
    public AgendamentoResponse criar(AgendamentoRequest request) {
        LocalDateTime dataHora = request.dataHora();
        validarHorario(dataHora);

        // As duas buscas travam as linhas (SELECT ... FOR UPDATE) até o fim da transação.
        // Dois pedidos ao mesmo tempo para o mesmo paciente ou médico entram em fila, então
        // o "horário livre?" abaixo sempre enxerga o que o pedido anterior gravou.
        // A ordem é sempre paciente -> médico, para duas transações nunca esperarem uma pela outra.
        Paciente paciente = buscarPacienteAtivo(request.pacienteId());
        Medico medico = buscarMedicoAtivo(request.medicoId());

        validarHorarioLivre(paciente, medico, dataHora);

        Agendamento agendamento = new Agendamento(
                paciente, medico, dataHora, normalizarTexto(request.observacao()));

        return AgendamentoResponse.de(repository.save(agendamento));
    }

    @Transactional
    public AgendamentoResponse reagendar(Long id, LocalDateTime novaDataHora) {
        validarHorario(novaDataHora);

        Agendamento agendamento = buscarParaAlterar(id);
        // trava paciente e médico, igual ao criar
        Paciente paciente = buscarPacienteAtivo(agendamento.getPaciente().getId());
        Medico medico = buscarMedicoAtivo(agendamento.getMedico().getId());

        // Confere tudo ANTES de mudar o agendamento. Se mudasse antes, o Hibernate gravaria
        // o novo horário no banco antes do "horário livre?" (auto-flush), e a consulta
        // encontraria o próprio agendamento.
        agendamento.validarReagendamento(novaDataHora);
        validarHorarioLivre(paciente, medico, novaDataHora);
        agendamento.reagendar(novaDataHora);

        return AgendamentoResponse.de(agendamento);
    }

    @Transactional(readOnly = true)
    public Page<AgendamentoResponse> listar(Long medicoId, Long pacienteId,
                                            StatusAgendamento status, LocalDate data,
                                            Pageable pageable) {
        LocalDateTime inicio = (data == null) ? null : data.atStartOfDay();
        LocalDateTime fim = (data == null) ? null : data.plusDays(1).atStartOfDay();

        return repository.buscar(medicoId, pacienteId, status, inicio, fim, pageable)
                .map(AgendamentoResponse::de);
    }

    @Transactional(readOnly = true)
    public AgendamentoResponse buscarPorId(Long id) {
        return AgendamentoResponse.de(buscarEntidade(id));
    }

    @Transactional
    public void confirmar(Long id) {
        buscarParaAlterar(id).confirmar();
    }

    @Transactional
    public void cancelar(Long id, String motivo) {
        buscarParaAlterar(id).cancelar(motivo.trim());
    }

    @Transactional
    public void registrarFalta(Long id) {
        buscarParaAlterar(id).registrarFalta();
    }

    private void validarHorarioLivre(Paciente paciente, Medico medico, LocalDateTime dataHora) {
        if (repository.existsByMedicoIdAndDataHoraAndStatusIn(
                medico.getId(), dataHora, StatusAgendamento.ATIVOS)) {
            throw new RegraDeNegocioException("O médico já possui um agendamento neste horário");
        }
        if (repository.existsByPacienteIdAndDataHoraAndStatusIn(
                paciente.getId(), dataHora, StatusAgendamento.ATIVOS)) {
            throw new RegraDeNegocioException("O paciente já possui um agendamento neste horário");
        }
    }

    private void validarHorario(LocalDateTime dataHora) {
        if (dataHora.getMinute() != 0 || dataHora.getSecond() != 0 || dataHora.getNano() != 0) {
            throw new RegraDeNegocioException("Os agendamentos devem começar em hora cheia (ex.: 08:00, 09:00)");
        }
        if (dataHora.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new RegraDeNegocioException("A clínica não funciona aos domingos");
        }
        if (dataHora.getHour() < HORA_ABERTURA || dataHora.getHour() > ULTIMO_HORARIO) {
            throw new RegraDeNegocioException(
                    "O horário deve ser entre " + HORA_ABERTURA + ":00 e " + ULTIMO_HORARIO + ":00");
        }
        if (dataHora.isBefore(LocalDateTime.now().plusMinutes(MINUTOS_MINIMOS_DE_ANTECEDENCIA))) {
            throw new RegraDeNegocioException(
                    "O agendamento precisa ser feito com pelo menos " + MINUTOS_MINIMOS_DE_ANTECEDENCIA + " minutos de antecedência");
        }
    }

    private Paciente buscarPacienteAtivo(Long id) {
        Paciente paciente = pacienteRepository.buscarComTrava(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado: " + id));
        if (!paciente.isAtivo()) {
            throw new RegraDeNegocioException("O paciente " + paciente.getNome() + " está inativo");
        }
        return paciente;
    }

    private Medico buscarMedicoAtivo(Long id) {
        Medico medico = medicoRepository.buscarComTrava(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Médico não encontrado: " + id));
        if (!medico.isAtivo()) {
            throw new RegraDeNegocioException("O médico " + medico.getNome() + " está inativo");
        }
        return medico;
    }

    private Agendamento buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado: " + id));
    }

    // Para mudar o status: trava o agendamento, assim duas mudanças ao mesmo tempo
    // (ex.: cancelar e registrar falta) não passam as duas.
    private Agendamento buscarParaAlterar(Long id) {
        return repository.buscarComTrava(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado: " + id));
    }

    private String normalizarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}