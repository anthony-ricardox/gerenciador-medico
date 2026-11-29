package com.gerenciador.medico.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AgendamentoRequest(

        @NotNull(message = "é obrigatório")
        Long pacienteId,

        @NotNull(message = "é obrigatório")
        Long medicoId,

        @NotNull(message = "é obrigatório")
        @Future(message = "deve ser uma data no futuro")
        LocalDateTime dataHora,

        @Size(max = 255, message = "deve ter no máximo 255 caracteres")
        String observacao
) {}