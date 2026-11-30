package com.gerenciador.medico.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.gerenciador.medico.model.Exame;
import com.gerenciador.medico.model.StatusExame;

public record ExameResponse(
        Long id,
        Long consultaId,
        Long pacienteId,
        String pacienteNome,
        Long medicoId,
        String medicoNome,
        String nome,
        String observacao,
        StatusExame status,
        LocalDateTime solicitadoEm,
        String resultado,
        LocalDate dataRealizacao,
        String motivoCancelamento) {

    public static ExameResponse de(Exame e) {
        return new ExameResponse(
                e.getId(),
                e.getConsulta().getId(),
                e.getPaciente().getId(),
                e.getPaciente().getNome(),
                e.getMedico().getId(),
                e.getMedico().getNome(),
                e.getNome(),
                e.getObservacao(),
                e.getStatus(),
                e.getSolicitadoEm(),
                e.getResultado(),
                e.getDataRealizacao(),
                e.getMotivoCancelamento());
    }
}