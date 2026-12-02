package com.gerenciador.medico.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

public record ReagendamentoRequest(

        @NotNull(message = "é obrigatório")
        @Future(message = "deve ser uma data no futuro")
        LocalDateTime dataHora
) {}
