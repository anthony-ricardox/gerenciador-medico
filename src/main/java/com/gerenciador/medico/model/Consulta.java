package com.gerenciador.medico.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "consulta")
public class Consulta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agendamento_id", nullable = false, unique = true)
    private Agendamento agendamento;

    @Column(name = "queixa_principal", nullable = false, length = 2000)
    private String queixaPrincipal;

    @Column(nullable = false, length = 2000)
    private String diagnostico;

    @Column(length = 2000)
    private String prescricao;

    @Column(length = 2000)
    private String observacoes;

    @Column(name = "registrada_em", nullable = false, updatable = false)
    private LocalDateTime registradaEm;

    protected Consulta() {
    }

    public Consulta(Agendamento agendamento, String queixaPrincipal, String diagnostico,
                    String prescricao, String observacoes) {
        this.agendamento = agendamento;
        this.queixaPrincipal = queixaPrincipal;
        this.diagnostico = diagnostico;
        this.prescricao = prescricao;
        this.observacoes = observacoes;
        this.registradaEm = LocalDateTime.now();
    }

    public Paciente getPaciente() { return agendamento.getPaciente(); }
    public Medico getMedico() { return agendamento.getMedico(); }

    public Long getId() { return id; }
    public Agendamento getAgendamento() { return agendamento; }
    public String getQueixaPrincipal() { return queixaPrincipal; }
    public String getDiagnostico() { return diagnostico; }
    public String getPrescricao() { return prescricao; }
    public String getObservacoes() { return observacoes; }
    public LocalDateTime getRegistradaEm() { return registradaEm; }
}