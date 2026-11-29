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
@Table(name = "agendamento")
public class Agendamento {

    private static final int HORAS_MINIMAS_PARA_CANCELAR = 24;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medico_id", nullable = false)
    private Medico medico;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAgendamento status;

    @Column(length = 255)
    private String observacao;

    @Column(name = "motivo_cancelamento", length = 255)
    private String motivoCancelamento;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    protected Agendamento() {
    }

    public Agendamento(Paciente paciente, Medico medico, LocalDateTime dataHora, String observacao) {
        this.paciente = paciente;
        this.medico = medico;
        this.dataHora = dataHora;
        this.observacao = observacao;
        this.status = StatusAgendamento.AGENDADO;
        this.criadoEm = LocalDateTime.now();
    }

    public void confirmar() {
        if (status != StatusAgendamento.AGENDADO) {
            throw new RegraDeNegocioException(
                    "Só é possível confirmar um agendamento com status AGENDADO (atual: " + status + ")");
        }
        status = StatusAgendamento.CONFIRMADO;
    }

    public void cancelar(String motivo) {
        exigirAtivo("cancelar");
        if (LocalDateTime.now().plusHours(HORAS_MINIMAS_PARA_CANCELAR).isAfter(dataHora)) {
            throw new RegraDeNegocioException(
                    "O cancelamento precisa ser feito com pelo menos " + HORAS_MINIMAS_PARA_CANCELAR + " horas de antecedência");
        }
        status = StatusAgendamento.CANCELADO;
        motivoCancelamento = motivo;
    }
        public void registrarRealizacao() {
        exigirAtivo("registrar consulta em");
        if (dataHora.toLocalDate().isAfter(LocalDate.now())) {
            throw new RegraDeNegocioException("A consulta só pode ser registrada a partir do dia do agendamento");
        }
        status = StatusAgendamento.REALIZADO;
    }

    public void registrarFalta() {
        exigirAtivo("registrar falta em");
        if (LocalDateTime.now().isBefore(dataHora)) {
            throw new RegraDeNegocioException("Só é possível registrar falta depois do horário do agendamento");
        }
        status = StatusAgendamento.FALTOU;
    }

    private void exigirAtivo(String acao) {
        if (!status.isAtivo()) {
            throw new RegraDeNegocioException(
                    "Não é possível " + acao + " um agendamento com status " + status);
        }
    }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public Medico getMedico() { return medico; }
    public LocalDateTime getDataHora() { return dataHora; }
    public StatusAgendamento getStatus() { return status; }
    public String getObservacao() { return observacao; }
    public String getMotivoCancelamento() { return motivoCancelamento; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}