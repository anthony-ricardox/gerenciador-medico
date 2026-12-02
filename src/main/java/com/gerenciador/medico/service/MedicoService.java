package com.gerenciador.medico.service;

import com.gerenciador.medico.dto.MedicoRequest;
import com.gerenciador.medico.dto.MedicoResponse;
import com.gerenciador.medico.exception.RecursoNaoEncontradoException;
import com.gerenciador.medico.exception.RegraDeNegocioException;
import com.gerenciador.medico.model.Especialidade;
import com.gerenciador.medico.model.Medico;
import com.gerenciador.medico.model.StatusAgendamento;
import com.gerenciador.medico.repository.AgendamentoRepository;
import com.gerenciador.medico.repository.EspecialidadeRepository;
import com.gerenciador.medico.repository.MedicoRepository;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MedicoService {

    private final MedicoRepository repository;
    private final EspecialidadeRepository especialidadeRepository;
    private final AgendamentoRepository agendamentoRepository;

    public MedicoService(MedicoRepository repository,
                         EspecialidadeRepository especialidadeRepository,
                         AgendamentoRepository agendamentoRepository) {
        this.repository = repository;
        this.especialidadeRepository = especialidadeRepository;
        this.agendamentoRepository = agendamentoRepository;
    }

    @Transactional
    public MedicoResponse criar(MedicoRequest request) {
        String crmUf = request.crmUf().toUpperCase();
        String email = request.email().trim().toLowerCase();

        if (repository.existsByCrmAndCrmUf(request.crm(), crmUf)) {
            throw new RegraDeNegocioException(
                    "Já existe um médico com o CRM " + request.crm() + "/" + crmUf);
        }
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new RegraDeNegocioException("Já existe um médico com o e-mail " + email);
        }

        Especialidade especialidade = buscarEspecialidade(request.especialidadeId());

        Medico medico = new Medico(
                request.nome().trim(),
                request.crm(),
                crmUf,
                email,
                normalizarTexto(request.telefone()),
                especialidade
        );

        return MedicoResponse.de(repository.save(medico));
    }

    @Transactional(readOnly = true)
    public Page<MedicoResponse> listar(Long especialidadeId, Boolean ativo, Pageable pageable) {
        return repository.buscar(especialidadeId, ativo, pageable)
                .map(MedicoResponse::de);
    }

    @Transactional(readOnly = true)
    public MedicoResponse buscarPorId(Long id) {
        return MedicoResponse.de(buscarEntidade(id));
    }

    @Transactional
    public MedicoResponse atualizar(Long id, MedicoRequest request) {
        Medico medico = buscarEntidade(id);

        String crmUf = request.crmUf().toUpperCase();
        String email = request.email().trim().toLowerCase();

        if (repository.existsByCrmAndCrmUfAndIdNot(request.crm(), crmUf, id)) {
            throw new RegraDeNegocioException(
                    "Já existe um médico com o CRM " + request.crm() + "/" + crmUf);
        }
        if (repository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new RegraDeNegocioException("Já existe um médico com o e-mail " + email);
        }

        medico.setNome(request.nome().trim());
        medico.setCrm(request.crm());
        medico.setCrmUf(crmUf);
        medico.setEmail(email);
        medico.setTelefone(normalizarTexto(request.telefone()));
        medico.setEspecialidade(buscarEspecialidade(request.especialidadeId()));

        return MedicoResponse.de(medico);
    }

    @Transactional
    public void inativar(Long id) {
        Medico medico = buscarEntidade(id);
        long agendamentosFuturos = agendamentoRepository.countByMedicoIdAndStatusInAndDataHoraAfter(
                id, StatusAgendamento.ATIVOS, LocalDateTime.now());
        if (agendamentosFuturos > 0) {
            throw new RegraDeNegocioException("Não é possível inativar o médico " + medico.getNome()
                    + ": existem " + agendamentosFuturos + " agendamento(s) futuro(s). Cancele-os antes.");
        }
        medico.setAtivo(false);
    }

    @Transactional
    public void ativar(Long id) {
        buscarEntidade(id).setAtivo(true);
    }

    private Medico buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Médico não encontrado: " + id));
    }

    private Especialidade buscarEspecialidade(Long id) {
        return especialidadeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Especialidade não encontrada: " + id));
    }

    private String normalizarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}