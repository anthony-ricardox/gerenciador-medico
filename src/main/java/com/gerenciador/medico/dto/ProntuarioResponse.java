package com.gerenciador.medico.dto;

import java.time.LocalDateTime;

import com.gerenciador.medico.model.Prontuario;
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
        LocalDateTime atualizadoEm
) {

    public static ProntuarioResponse de(Prontuario p) {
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
                p.getAtualizadoEm()
        );
    }
}