package com.gerenciador.medico.dto;

import com.gerenciador.medico.model.TipoSanguineo;

import jakarta.validation.constraints.Size;

public record ProntuarioRequest(

        TipoSanguineo tipoSanguineo,

        @Size(max = 2000, message = "deve ter no máximo 2000 caracteres")
        String alergias,

        @Size(max = 2000, message = "deve ter no máximo 2000 caracteres")
        String doencasCronicas,

        @Size(max = 2000, message = "deve ter no máximo 2000 caracteres")
        String medicamentosEmUso,

        @Size(max = 2000, message = "deve ter no máximo 2000 caracteres")
        String observacoes
) {}