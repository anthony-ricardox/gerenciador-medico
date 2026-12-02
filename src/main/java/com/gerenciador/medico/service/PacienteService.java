package com.gerenciador.medico.service;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gerenciador.medico.dto.PacienteRequest;
import com.gerenciador.medico.dto.PacienteResponse;
import com.gerenciador.medico.exception.DadosInvalidosException;
import com.gerenciador.medico.exception.RecursoNaoEncontradoException;
import com.gerenciador.medico.exception.RegraDeNegocioException;
import com.gerenciador.medico.model.Convenio;
import com.gerenciador.medico.model.Paciente;
import com.gerenciador.medico.model.StatusAgendamento;
import com.gerenciador.medico.repository.AgendamentoRepository;
import com.gerenciador.medico.repository.ConvenioRepository;
import com.gerenciador.medico.repository.PacienteRepository;

@Service
public class PacienteService {

    private final PacienteRepository repository;
    private final ConvenioRepository convenioRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final ProntuarioService prontuarioService;

    public PacienteService(PacienteRepository repository, ConvenioRepository convenioRepository,
                           AgendamentoRepository agendamentoRepository, ProntuarioService prontuarioService) {
        this.repository = repository;
        this.convenioRepository = convenioRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.prontuarioService = prontuarioService;
    }

    @Transactional
    public PacienteResponse criar(PacienteRequest request) {
        validarConvenioECarteirinha(request);

        String cpf = somenteDigitos(request.cpf());
        if (repository.existsByCpf(cpf)) {
            throw new RegraDeNegocioException("Já existe um paciente com o CPF " + cpf);
        }

        Paciente paciente = new Paciente(
                request.nome().trim(),
                cpf,
                request.dataNascimento(),
                normalizarEmail(request.email()),
                normalizarTexto(request.telefone())
        );
        aplicarConvenio(paciente, request);

        Paciente salvo = repository.save(paciente);
        prontuarioService.abrirPara(salvo);
        return PacienteResponse.de(salvo);
    }

    @Transactional(readOnly = true)
    public Page<PacienteResponse> listar(String nome, Boolean ativo, Pageable pageable) {
        return repository.buscar(normalizarTexto(nome), ativo, pageable)
                .map(PacienteResponse::de);
    }

    @Transactional(readOnly = true)
    public PacienteResponse buscarPorId(Long id) {
        return PacienteResponse.de(buscarEntidade(id));
    }

    @Transactional
    public PacienteResponse atualizar(Long id, PacienteRequest request) {
        validarConvenioECarteirinha(request);

        Paciente paciente = buscarEntidade(id);

        String cpf = somenteDigitos(request.cpf());
        if (repository.existsByCpfAndIdNot(cpf, id)) {
            throw new RegraDeNegocioException("Já existe um paciente com o CPF " + cpf);
        }

        paciente.setNome(request.nome().trim());
        paciente.setCpf(cpf);
        paciente.setDataNascimento(request.dataNascimento());
        paciente.setEmail(normalizarEmail(request.email()));
        paciente.setTelefone(normalizarTexto(request.telefone()));
        aplicarConvenio(paciente, request);

        return PacienteResponse.de(paciente);
    }

    @Transactional
    public void inativar(Long id) {
        Paciente paciente = buscarEntidade(id);
        long agendamentosFuturos = agendamentoRepository.countByPacienteIdAndStatusInAndDataHoraAfter(
                id, StatusAgendamento.ATIVOS, LocalDateTime.now());
        if (agendamentosFuturos > 0) {
            throw new RegraDeNegocioException("Não é possível inativar o paciente " + paciente.getNome()
                    + ": existem " + agendamentosFuturos + " agendamento(s) futuro(s). Cancele-os antes.");
        }
        paciente.setAtivo(false);
    }

    @Transactional
    public void ativar(Long id) {
        buscarEntidade(id).setAtivo(true);
    }

    // Convênio e carteirinha andam juntos: ou vêm os dois, ou nenhum (paciente particular).
    // É erro nos dados enviados, então é 400 (e não 409).
    private void validarConvenioECarteirinha(PacienteRequest request) {
        boolean temConvenio = request.convenioId() != null;
        boolean temCarteirinha = normalizarTexto(request.numeroCarteirinha()) != null;

        if (temConvenio && !temCarteirinha) {
            throw new DadosInvalidosException("numeroCarteirinha", "é obrigatório quando o convênio é informado");
        }
        if (temCarteirinha && !temConvenio) {
            throw new DadosInvalidosException("convenioId", "é obrigatório quando a carteirinha é informada");
        }
    }

    private void aplicarConvenio(Paciente paciente, PacienteRequest request) {
        if (request.convenioId() == null) {
            paciente.tornarParticular();
            return;
        }
        String carteirinha = request.numeroCarteirinha().trim();

        // O paciente continua com o MESMO convênio: não confere a vigência de novo.
        // Se conferisse, um convênio que venceu depois travaria qualquer edição do paciente
        // (até trocar o telefone).
        Convenio atual = paciente.getConvenio();
        if (atual != null && atual.getId().equals(request.convenioId())) {
            paciente.vincularConvenio(atual, carteirinha);
            return;
        }

        // Convênio novo: aí sim precisa estar vigente.
        Convenio convenio = convenioRepository.findById(request.convenioId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Convênio não encontrado: " + request.convenioId()));

        if (!convenio.estaVigente()) {
            throw new RegraDeNegocioException("O convênio " + convenio.getNome() + " não está vigente");
        }

        paciente.vincularConvenio(convenio, carteirinha);
    }

    private Paciente buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado: " + id));
    }

    private String somenteDigitos(String valor) {
        return valor.replaceAll("\\D", "");
    }

    private String normalizarEmail(String email) {
        String texto = normalizarTexto(email);
        return texto == null ? null : texto.toLowerCase();
    }

    private String normalizarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}