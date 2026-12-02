package com.gerenciador.medico.dto;

import com.gerenciador.medico.validation.Telefone;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MedicoRequest(

        @NotBlank(message = "é obrigatório")
        @Size(max = 150, message = "deve ter no máximo 150 caracteres")
        String nome,

        @NotBlank(message = "é obrigatório")
        @Pattern(regexp = "\\d{4,10}", message = "deve conter de 4 a 10 dígitos")
        String crm,

        // só aceita as 27 siglas que existem (maiúsculas ou minúsculas; o service converte para maiúsculas)
        @NotBlank(message = "é obrigatório")
        @Pattern(regexp = "AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO",
                flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "deve ser a sigla de um estado brasileiro (ex.: SP, RJ, MG)")
        String crmUf,

        @NotBlank(message = "é obrigatório")
        @Email(message = "formato inválido")
        @Size(max = 150, message = "deve ter no máximo 150 caracteres")
        String email,

        @Size(max = 20, message = "deve ter no máximo 20 caracteres")
        @Telefone
        String telefone,

        @NotNull(message = "é obrigatório")
        Long especialidadeId
) {}
