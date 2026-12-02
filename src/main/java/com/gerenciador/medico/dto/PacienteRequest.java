package com.gerenciador.medico.dto;

import java.time.LocalDate;

import org.hibernate.validator.constraints.br.CPF;

import com.gerenciador.medico.validation.DataDeNascimento;
import com.gerenciador.medico.validation.Telefone;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PacienteRequest(

        @NotBlank(message = "é obrigatório")
        @Size(max = 150, message = "deve ter no máximo 150 caracteres")
        String nome,

        @NotBlank(message = "é obrigatório")
        @CPF(message = "inválido")
        String cpf,

        @NotNull(message = "é obrigatório")
        @DataDeNascimento
        LocalDate dataNascimento,

        @Email(message = "formato inválido")
        @Size(max = 150, message = "deve ter no máximo 150 caracteres")
        String email,

        @Size(max = 20, message = "deve ter no máximo 20 caracteres")
        @Telefone
        String telefone,

        Long convenioId,

        @Size(max = 30, message = "deve ter no máximo 30 caracteres")
        String numeroCarteirinha
) {}