package com.gerenciador.medico.service;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gerenciador.medico.dto.ConvenioRequest;
import com.gerenciador.medico.dto.ConvenioResponse;
import com.gerenciador.medico.exception.DadosInvalidosException;
import com.gerenciador.medico.exception.RecursoNaoEncontradoException;
import com.gerenciador.medico.exception.RegraDeNegocioException;
import com.gerenciador.medico.model.Convenio;
import com.gerenciador.medico.repository.ConvenioRepository;

@Service
public class ConvenioService {

    private final ConvenioRepository repository;

    public ConvenioService(ConvenioRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ConvenioResponse criar(ConvenioRequest request) {
        validarVigencia(request.inicioVigencia(), request.fimVigencia());

        String nome = request.nome().trim();
        if (repository.existsByNomeIgnoreCase(nome)) {
            throw new RegraDeNegocioException("Já existe um convênio com o nome: " + nome);
        }
        if (repository.existsByRegistroAns(request.registroAns())) {
            throw new RegraDeNegocioException("Já existe um convênio com o registro ANS " + request.registroAns());
        }

        Convenio convenio = new Convenio(
                nome,
                request.registroAns(),
                request.tipo(),
                normalizarTexto(request.telefone()),
                request.inicioVigencia(),
                request.fimVigencia()
        );

        return ConvenioResponse.de(repository.save(convenio));
    }

    @Transactional(readOnly = true)
    public Page<ConvenioResponse> listar(Boolean ativo, Pageable pageable) {
        Page<Convenio> pagina = (ativo == null)
                ? repository.findAll(pageable)
                : repository.findByAtivo(ativo, pageable);

        return pagina.map(ConvenioResponse::de);
    }

    @Transactional(readOnly = true)
    public ConvenioResponse buscarPorId(Long id) {
        return ConvenioResponse.de(buscarEntidade(id));
    }

    @Transactional
    public ConvenioResponse atualizar(Long id, ConvenioRequest request) {
        validarVigencia(request.inicioVigencia(), request.fimVigencia());

        Convenio convenio = buscarEntidade(id);

        String nome = request.nome().trim();
        if (repository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RegraDeNegocioException("Já existe um convênio com o nome: " + nome);
        }
        if (repository.existsByRegistroAnsAndIdNot(request.registroAns(), id)) {
            throw new RegraDeNegocioException("Já existe um convênio com o registro ANS " + request.registroAns());
        }

        convenio.setNome(nome);
        convenio.setRegistroAns(request.registroAns());
        convenio.setTipo(request.tipo());
        convenio.setTelefone(normalizarTexto(request.telefone()));
        convenio.setInicioVigencia(request.inicioVigencia());
        convenio.setFimVigencia(request.fimVigencia());

        return ConvenioResponse.de(convenio);
    }

    @Transactional
    public void inativar(Long id) {
        buscarEntidade(id).setAtivo(false);
    }

    @Transactional
    public void ativar(Long id) {
        buscarEntidade(id).setAtivo(true);
    }

    // erro nos dados enviados (compara dois campos), então é 400 e não 409
    private void validarVigencia(LocalDate inicio, LocalDate fim) {
        if (fim != null && fim.isBefore(inicio)) {
            throw new DadosInvalidosException("fimVigencia", "não pode ser anterior ao início da vigência");
        }
    }

    private Convenio buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Convênio não encontrado: " + id));
    }

    private String normalizarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}