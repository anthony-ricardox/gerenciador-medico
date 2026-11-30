package com.gerenciador.medico.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ExameRequest(

        @NotNull(message = "é obrigatório")
        Long consultaId,

        @NotBlank(message = "é obrigatório")
        @Size(max = 150, message = "deve ter no máximo 150 caracteres")
        String nome,

        @Size(max = 500, message = "deve ter no máximo 500 caracteres")
        String observacao
) {}