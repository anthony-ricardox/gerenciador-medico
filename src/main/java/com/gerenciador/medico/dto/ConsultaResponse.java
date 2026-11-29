package com.gerenciador.medico.dto;

import java.time.LocalDateTime;

import com.gerenciador.medico.model.Consulta;

public record ConsultaResponse(
        Long id,
        Long agendamentoId,
        LocalDateTime dataHoraAgendamento,
        LocalDateTime registradaEm,
        Long pacienteId,
        String pacienteNome,
        Long medicoId,
        String medicoNome,
        String especialidade,
        String queixaPrincipal,
        String diagnostico,
        String prescricao,
        String observacoes) {

    public static ConsultaResponse de(Consulta c) {
        return new ConsultaResponse(
                c.getId(),
                c.getAgendamento().getId(),
                c.getAgendamento().getDataHora(),
                c.getRegistradaEm(),
                c.getPaciente().getId(),
                c.getPaciente().getNome(),
                c.getMedico().getId(),
                c.getMedico().getNome(),
                c.getMedico().getEspecialidade().getNome(),
                c.getQueixaPrincipal(),
                c.getDiagnostico(),
                c.getPrescricao(),
                c.getObservacoes());
    }
}