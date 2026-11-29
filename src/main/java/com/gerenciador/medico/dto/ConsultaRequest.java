package com.gerenciador.medico.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConsultaRequest(

        @NotNull(message = "é obrigatório")
        Long agendamentoId,

        @NotBlank(message = "é obrigatório")
        @Size(max = 2000, message = "deve ter no máximo 2000 caracteres")
        String queixaPrincipal,

        @NotBlank(message = "é obrigatório")
        @Size(max = 2000, message = "deve ter no máximo 2000 caracteres")
        String diagnostico,

        @Size(max = 2000, message = "deve ter no máximo 2000 caracteres")
        String prescricao,

        @Size(max = 2000, message = "deve ter no máximo 2000 caracteres")
        String observacoes
) {}