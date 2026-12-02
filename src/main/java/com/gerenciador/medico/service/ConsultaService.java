package com.gerenciador.medico.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gerenciador.medico.dto.ConsultaRequest;
import com.gerenciador.medico.dto.ConsultaResponse;
import com.gerenciador.medico.exception.RecursoNaoEncontradoException;
import com.gerenciador.medico.exception.RegraDeNegocioException;
import com.gerenciador.medico.model.Agendamento;
import com.gerenciador.medico.model.Consulta;
import com.gerenciador.medico.repository.AgendamentoRepository;
import com.gerenciador.medico.repository.ConsultaRepository;

@Service
public class ConsultaService {

    private final ConsultaRepository repository;
    private final AgendamentoRepository agendamentoRepository;

    public ConsultaService(ConsultaRepository repository,
            AgendamentoRepository agendamentoRepository) {
        this.repository = repository;
        this.agendamentoRepository = agendamentoRepository;
    }

    @Transactional
    public ConsultaResponse registrar(ConsultaRequest request) {
        Long agendamentoId = request.agendamentoId();

        // trava o agendamento: registrar a consulta e cancelar ao mesmo tempo não passam os dois
        Agendamento agendamento = agendamentoRepository.buscarComTrava(agendamentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado: " + agendamentoId));

        if (repository.existsByAgendamentoId(agendamentoId)) {
            throw new RegraDeNegocioException("Já existe uma consulta registrada para o agendamento " + agendamentoId);
        }

        agendamento.registrarRealizacao();

        Consulta consulta = new Consulta(
                agendamento,
                request.queixaPrincipal().trim(),
                request.diagnostico().trim(),
                normalizarTexto(request.prescricao()),
                normalizarTexto(request.observacoes()));

        return ConsultaResponse.de(repository.save(consulta));
    }

    @Transactional(readOnly = true)
    public Page<ConsultaResponse> listar(Long pacienteId, Long medicoId, Pageable pageable) {
        return repository.buscar(pacienteId, medicoId, pageable)
                .map(ConsultaResponse::de);
    }

    @Transactional(readOnly = true)
    public ConsultaResponse buscarPorId(Long id) {
        Consulta consulta = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Consulta não encontrada: " + id));
        return ConsultaResponse.de(consulta);
    }

    private String normalizarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}