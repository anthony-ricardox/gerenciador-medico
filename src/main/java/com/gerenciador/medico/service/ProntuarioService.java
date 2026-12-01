package com.gerenciador.medico.service;

import com.gerenciador.medico.dto.ProntuarioRequest;
import com.gerenciador.medico.dto.ProntuarioResponse;
import com.gerenciador.medico.exception.RecursoNaoEncontradoException;
import com.gerenciador.medico.model.Paciente;
import com.gerenciador.medico.model.Prontuario;
import com.gerenciador.medico.repository.PacienteRepository;
import com.gerenciador.medico.repository.ProntuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProntuarioService {

    private final ProntuarioRepository repository;
    private final PacienteRepository pacienteRepository;

    public ProntuarioService(ProntuarioRepository repository, PacienteRepository pacienteRepository) {
        this.repository = repository;
        this.pacienteRepository = pacienteRepository;
    }

    @Transactional
    public Prontuario abrirPara(Paciente paciente) {
        return repository.save(new Prontuario(paciente));
    }

    @Transactional(readOnly = true)
    public ProntuarioResponse buscarPorPaciente(Long pacienteId) {
        return ProntuarioResponse.de(buscarEntidade(pacienteId));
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
        return ProntuarioResponse.de(prontuario);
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