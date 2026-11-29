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

        Paciente paciente = buscarPacienteAtivo(request.pacienteId());
        Medico medico = buscarMedicoAtivo(request.medicoId());

        if (repository.existsByMedicoIdAndDataHoraAndStatusIn(
                medico.getId(), dataHora, StatusAgendamento.ATIVOS)) {
            throw new RegraDeNegocioException("O médico já possui um agendamento neste horário");
        }
        if (repository.existsByPacienteIdAndDataHoraAndStatusIn(
                paciente.getId(), dataHora, StatusAgendamento.ATIVOS)) {
            throw new RegraDeNegocioException("O paciente já possui um agendamento neste horário");
        }

        Agendamento agendamento = new Agendamento(
                paciente, medico, dataHora, normalizarTexto(request.observacao()));

        return AgendamentoResponse.de(repository.save(agendamento));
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
        buscarEntidade(id).confirmar();
    }

    @Transactional
    public void cancelar(Long id, String motivo) {
        buscarEntidade(id).cancelar(motivo.trim());
    }

    @Transactional
    public void registrarFalta(Long id) {
        buscarEntidade(id).registrarFalta();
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
        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado: " + id));
        if (!paciente.isAtivo()) {
            throw new RegraDeNegocioException("O paciente " + paciente.getNome() + " está inativo");
        }
        return paciente;
    }

    private Medico buscarMedicoAtivo(Long id) {
        Medico medico = medicoRepository.findById(id)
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

    private String normalizarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}