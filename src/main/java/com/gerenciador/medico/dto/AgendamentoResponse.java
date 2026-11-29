package com.gerenciador.medico.dto;

import java.time.LocalDateTime;

import com.gerenciador.medico.model.Agendamento;
import com.gerenciador.medico.model.StatusAgendamento;

public record AgendamentoResponse(
        Long id,
        LocalDateTime dataHora,
        StatusAgendamento status,
        String observacao,
        String motivoCancelamento,
        Long pacienteId,
        String pacienteNome,
        Long medicoId,
        String medicoNome,
        String especialidade
) {

    public static AgendamentoResponse de(Agendamento a) {
        return new AgendamentoResponse(
                a.getId(),
                a.getDataHora(),
                a.getStatus(),
                a.getObservacao(),
                a.getMotivoCancelamento(),
                a.getPaciente().getId(),
                a.getPaciente().getNome(),
                a.getMedico().getId(),
                a.getMedico().getNome(),
                a.getMedico().getEspecialidade().getNome()
        );
    }
}