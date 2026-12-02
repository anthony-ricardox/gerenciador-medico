package com.gerenciador.medico.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gerenciador.medico.dto.ExameRequest;
import com.gerenciador.medico.dto.ExameResponse;
import com.gerenciador.medico.dto.ResultadoExameRequest;
import com.gerenciador.medico.exception.RecursoNaoEncontradoException;
import com.gerenciador.medico.exception.RegraDeNegocioException;
import com.gerenciador.medico.model.Consulta;
import com.gerenciador.medico.model.Exame;
import com.gerenciador.medico.model.StatusExame;
import com.gerenciador.medico.repository.ConsultaRepository;
import com.gerenciador.medico.repository.ExameRepository;

@Service
public class ExameService {

    private final ExameRepository repository;
    private final ConsultaRepository consultaRepository;

    public ExameService(ExameRepository repository, ConsultaRepository consultaRepository) {
        this.repository = repository;
        this.consultaRepository = consultaRepository;
    }

    @Transactional
    public ExameResponse solicitar(ExameRequest request) {
        Long consultaId = request.consultaId();

        // Trava a consulta (SELECT ... FOR UPDATE). Pedidos simultâneos para a mesma consulta
        // entram em fila: o segundo só confere "já existe?" depois que o primeiro gravou.
        // Sem a trava, 10 cliques ao mesmo tempo criavam 8 exames iguais.
        // Importante: a trava tem que ser a PRIMEIRA leitura da transação (no MySQL, a "foto"
        // dos dados é tirada na primeira leitura comum; se ela viesse antes, o "já existe?" não
        // enxergaria o exame gravado pelo outro pedido).
        Consulta consulta = consultaRepository.buscarComTrava(consultaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Consulta não encontrada: " + consultaId));

        String nome = request.nome().trim();
        if (repository.existsByConsultaIdAndNomeIgnoreCaseAndStatus(consultaId, nome, StatusExame.SOLICITADO)) {
            throw new RegraDeNegocioException(
                    "O exame " + nome + " já foi solicitado nesta consulta e ainda aguarda resultado");
        }

        Exame exame = new Exame(consulta, nome, normalizarTexto(request.observacao()));
        return ExameResponse.de(repository.save(exame));
    }

    @Transactional(readOnly = true)
    public Page<ExameResponse> listar(Long pacienteId, Long consultaId, StatusExame status, Pageable pageable) {
        return repository.buscar(pacienteId, consultaId, status, pageable)
                .map(ExameResponse::de);
    }

    @Transactional(readOnly = true)
    public ExameResponse buscarPorId(Long id) {
        return ExameResponse.de(buscarEntidade(id));
    }

    @Transactional
    public void registrarResultado(Long id, ResultadoExameRequest request) {
        buscarParaAlterar(id).registrarResultado(request.resultado().trim(), request.dataRealizacao());
    }

    @Transactional
    public void cancelar(Long id, String motivo) {
        buscarParaAlterar(id).cancelar(motivo.trim());
    }

    private Exame buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Exame não encontrado: " + id));
    }

    // Para mudar o status: trava o exame, assim "registrar resultado" e "cancelar" ao mesmo
    // tempo não passam os dois (o segundo espera e vê que o status já mudou).
    private Exame buscarParaAlterar(Long id) {
        return repository.buscarComTrava(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Exame não encontrado: " + id));
    }

    private String normalizarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}