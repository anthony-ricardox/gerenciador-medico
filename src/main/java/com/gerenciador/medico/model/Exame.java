package com.gerenciador.medico.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.gerenciador.medico.exception.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "exame")
public class Exame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consulta_id", nullable = false)
    private Consulta consulta;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(length = 500)
    private String observacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusExame status;

    @Column(length = 4000)
    private String resultado;

    @Column(name = "data_realizacao")
    private LocalDate dataRealizacao;

    @Column(name = "motivo_cancelamento", length = 255)
    private String motivoCancelamento;

    @Column(name = "solicitado_em", nullable = false, updatable = false)
    private LocalDateTime solicitadoEm;

    protected Exame() {
    }

    public Exame(Consulta consulta, String nome, String observacao) {
        this.consulta = consulta;
        this.nome = nome;
        this.observacao = observacao;
        this.status = StatusExame.SOLICITADO;
        this.solicitadoEm = LocalDateTime.now();
    }

    public void registrarResultado(String resultado, LocalDate dataRealizacao) {
        exigirSolicitado("registrar o resultado de");
        if (dataRealizacao.isBefore(solicitadoEm.toLocalDate())) {
            throw new RegraDeNegocioException("A data de realização não pode ser anterior à solicitação ("
                    + solicitadoEm.toLocalDate() + ")");
        }
        this.resultado = resultado;
        this.dataRealizacao = dataRealizacao;
        this.status = StatusExame.REALIZADO;
    }

    public void cancelar(String motivo) {
        exigirSolicitado("cancelar");
        this.motivoCancelamento = motivo;
        this.status = StatusExame.CANCELADO;
    }

    private void exigirSolicitado(String acao) {
        if (status != StatusExame.SOLICITADO) {
            throw new RegraDeNegocioException("Não é possível " + acao + " um exame com status " + status);
        }
    }

    public Paciente getPaciente() { return consulta.getPaciente(); }
    public Medico getMedico() { return consulta.getMedico(); }

    public Long getId() { return id; }
    public Consulta getConsulta() { return consulta; }
    public String getNome() { return nome; }
    public String getObservacao() { return observacao; }
    public StatusExame getStatus() { return status; }
    public String getResultado() { return resultado; }
    public LocalDate getDataRealizacao() { return dataRealizacao; }
    public String getMotivoCancelamento() { return motivoCancelamento; }
    public LocalDateTime getSolicitadoEm() { return solicitadoEm; }
}