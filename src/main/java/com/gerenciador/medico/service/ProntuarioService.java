package com.gerenciador.medico.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.gerenciador.medico.dto.ProntuarioRequest;
import com.gerenciador.medico.dto.ProntuarioResponse;
import com.gerenciador.medico.exception.RecursoNaoEncontradoException;
import com.gerenciador.medico.model.Consulta;
import com.gerenciador.medico.model.Exame;
import com.gerenciador.medico.model.Paciente;
import com.gerenciador.medico.model.Prontuario;
import com.gerenciador.medico.repository.ConsultaRepository;
import com.gerenciador.medico.repository.ExameRepository;
import com.gerenciador.medico.repository.PacienteRepository;
import com.gerenciador.medico.repository.ProntuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProntuarioService {

    private final ProntuarioRepository repository;
    private final PacienteRepository pacienteRepository;
    private final ConsultaRepository consultaRepository;
    private final ExameRepository exameRepository;

    public ProntuarioService(ProntuarioRepository repository, PacienteRepository pacienteRepository,
                             ConsultaRepository consultaRepository, ExameRepository exameRepository) {
        this.repository = repository;
        this.pacienteRepository = pacienteRepository;
        this.consultaRepository = consultaRepository;
        this.exameRepository = exameRepository;
    }

    @Transactional
    public Prontuario abrirPara(Paciente paciente) {
        return repository.save(new Prontuario(paciente));
    }

    @Transactional(readOnly = true)
    public ProntuarioResponse buscarPorPaciente(Long pacienteId) {
        return montarResposta(buscarEntidade(pacienteId));
    }

    @Transactional
    public ProntuarioResponse atualizar(Long pacienteId, ProntuarioRequest request) {
        Prontuario prontuario = buscarEntidade(pacienteId);

        prontuario.setTipoSanguineo(request.tipoSanguineo());
        prontuario.setAlergias(limpar(request.alergias()));
        prontuario.setDoencasCronicas(limpar(request.doencasCronicas()));
        prontuario.setMedicamentosEmUso(limpar(request.medicamentosEmUso()));
        prontuario.setObservacoes(limpar(request.observacoes()));

        repository.flush();
        return montarResposta(prontuario);
    }

    // PATCH: só altera os campos que vieram no JSON.
    // Campo ausente (null) = não mexe. Texto vazio ("") = apaga aquele campo.
    @Transactional
    public ProntuarioResponse atualizarParcialmente(Long pacienteId, ProntuarioRequest request) {
        Prontuario prontuario = buscarEntidade(pacienteId);

        if (request.tipoSanguineo() != null) {
            prontuario.setTipoSanguineo(request.tipoSanguineo());
        }
        if (request.alergias() != null) {
            prontuario.setAlergias(limpar(request.alergias()));
        }
        if (request.doencasCronicas() != null) {
            prontuario.setDoencasCronicas(limpar(request.doencasCronicas()));
        }
        if (request.medicamentosEmUso() != null) {
            prontuario.setMedicamentosEmUso(limpar(request.medicamentosEmUso()));
        }
        if (request.observacoes() != null) {
            prontuario.setObservacoes(limpar(request.observacoes()));
        }

        repository.flush();
        return montarResposta(prontuario);
    }

    // Junta os dados clínicos com o histórico. São sempre 2 consultas ao banco
    // (uma para as consultas, outra para os exames), não importa o tamanho do histórico.
    private ProntuarioResponse montarResposta(Prontuario prontuario) {
        Long pacienteId = prontuario.getPaciente().getId();

        List<Consulta> consultas = consultaRepository.buscarHistoricoDoPaciente(pacienteId);
        Map<Long, List<Exame>> examesPorConsulta = exameRepository.buscarPorPaciente(pacienteId).stream()
                .collect(Collectors.groupingBy(exame -> exame.getConsulta().getId()));

        return ProntuarioResponse.de(prontuario, consultas, examesPorConsulta);
    }

    private Prontuario buscarEntidade(Long pacienteId) {
        if (!pacienteRepository.existsById(pacienteId)) {
            throw new RecursoNaoEncontradoException("Paciente não encontrado: " + pacienteId);
        }
        return repository.findByPacienteId(pacienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Prontuário não encontrado para o paciente: " + pacienteId));
    }

    private String limpar(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}
