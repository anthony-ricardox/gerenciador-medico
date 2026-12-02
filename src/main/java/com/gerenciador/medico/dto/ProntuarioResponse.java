package com.gerenciador.medico.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.gerenciador.medico.model.Consulta;
import com.gerenciador.medico.model.Exame;
import com.gerenciador.medico.model.Prontuario;
import com.gerenciador.medico.model.StatusExame;
import com.gerenciador.medico.model.TipoSanguineo;

public record ProntuarioResponse(
        Long id,
        Long pacienteId,
        String pacienteNome,
        TipoSanguineo tipoSanguineo,
        String alergias,
        String doencasCronicas,
        String medicamentosEmUso,
        String observacoes,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm,
        List<ConsultaNoHistorico> historico
) {

    public static ProntuarioResponse de(Prontuario p, List<Consulta> consultas,
                                        Map<Long, List<Exame>> examesPorConsulta) {
        List<ConsultaNoHistorico> historico = consultas.stream()
                .map(c -> ConsultaNoHistorico.de(c, examesPorConsulta.getOrDefault(c.getId(), List.of())))
                .toList();

        return new ProntuarioResponse(
                p.getId(),
                p.getPaciente().getId(),
                p.getPaciente().getNome(),
                p.getTipoSanguineo(),
                p.getAlergias(),
                p.getDoencasCronicas(),
                p.getMedicamentosEmUso(),
                p.getObservacoes(),
                p.getCriadoEm(),
                p.getAtualizadoEm(),
                historico
        );
    }

    // Uma consulta do paciente, com os exames pedidos nela
    public record ConsultaNoHistorico(
            Long consultaId,
            LocalDateTime dataHora,
            String medicoNome,
            String especialidade,
            String queixaPrincipal,
            String diagnostico,
            String prescricao,
            List<ExameNoHistorico> exames
    ) {

        static ConsultaNoHistorico de(Consulta c, List<Exame> exames) {
            return new ConsultaNoHistorico(
                    c.getId(),
                    c.getAgendamento().getDataHora(),
                    c.getMedico().getNome(),
                    c.getMedico().getEspecialidade().getNome(),
                    c.getQueixaPrincipal(),
                    c.getDiagnostico(),
                    c.getPrescricao(),
                    exames.stream().map(ExameNoHistorico::de).toList()
            );
        }
    }

    // Resumo de um exame dentro do histórico
    public record ExameNoHistorico(
            Long exameId,
            String nome,
            StatusExame status,
            String resultado,
            LocalDate dataRealizacao
    ) {

        static ExameNoHistorico de(Exame e) {
            return new ExameNoHistorico(
                    e.getId(),
                    e.getNome(),
                    e.getStatus(),
                    e.getResultado(),
                    e.getDataRealizacao()
            );
        }
    }
}
