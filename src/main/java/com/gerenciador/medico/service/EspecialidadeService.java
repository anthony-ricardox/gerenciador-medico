package com.gerenciador.medico.service;

import com.gerenciador.medico.dto.EspecialidadeRequest;
import com.gerenciador.medico.dto.EspecialidadeResponse;
import com.gerenciador.medico.exception.RecursoNaoEncontradoException;
import com.gerenciador.medico.exception.RegraDeNegocioException;
import com.gerenciador.medico.model.Especialidade;
import com.gerenciador.medico.repository.EspecialidadeRepository;
import com.gerenciador.medico.repository.MedicoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EspecialidadeService {

    private final EspecialidadeRepository repository;
    private final MedicoRepository medicoRepository;

    public EspecialidadeService(EspecialidadeRepository repository,
                                MedicoRepository medicoRepository) {
        this.repository = repository;
        this.medicoRepository = medicoRepository;
    }

    @Transactional
    public EspecialidadeResponse criar(EspecialidadeRequest request) {
        String nome = request.nome().trim();
        if (repository.existsByNomeIgnoreCase(nome)) {
            throw new RegraDeNegocioException("Já existe uma especialidade com o nome: " + nome);
        }
        Especialidade nova = new Especialidade(null, nome, normalizarDescricao(request.descricao()));
        return EspecialidadeResponse.de(repository.save(nova));
    }

    @Transactional(readOnly = true)
    public List<EspecialidadeResponse> listar() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "nome")).stream()
                .map(EspecialidadeResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public EspecialidadeResponse buscarPorId(Long id) {
        return EspecialidadeResponse.de(buscarEntidade(id));
    }

    @Transactional
    public EspecialidadeResponse atualizar(Long id, EspecialidadeRequest request) {
        Especialidade especialidade = buscarEntidade(id);
        String nome = request.nome().trim();

        if (repository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RegraDeNegocioException("Já existe uma especialidade com o nome: " + nome);
        }
        especialidade.setNome(nome);
        especialidade.setDescricao(normalizarDescricao(request.descricao()));
        return EspecialidadeResponse.de(especialidade);
    }

    @Transactional
    public void deletar(Long id) {
        Especialidade especialidade = buscarEntidade(id);
        if (medicoRepository.existsByEspecialidadeId(id)) {
            throw new RegraDeNegocioException(
                    "Não é possível excluir a especialidade " + especialidade.getNome()
                    + " porque existem médicos vinculados a ela");
        }
        repository.delete(especialidade);
    }

    private Especialidade buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Especialidade não encontrada: " + id));
    }

    private String normalizarDescricao(String descricao) {
        if (descricao == null) {
            return null;
        }
        String descricaoNormalizada = descricao.trim();
        return descricaoNormalizada.isEmpty() ? null : descricaoNormalizada;
    }
}