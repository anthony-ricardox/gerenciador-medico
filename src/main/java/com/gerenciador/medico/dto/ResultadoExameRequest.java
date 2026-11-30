package com.gerenciador.medico.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record ResultadoExameRequest(

        @NotBlank(message = "é obrigatório")
        @Size(max = 4000, message = "deve ter no máximo 4000 caracteres")
        String resultado,

        @NotNull(message = "é obrigatória")
        @PastOrPresent(message = "não pode estar no futuro")
        LocalDate dataRealizacao
) {}