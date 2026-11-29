package com.gerenciador.medico.dto;

import java.time.LocalDate;

import com.gerenciador.medico.model.Paciente;

public record PacienteResponse(
        Long id,
        String nome,
        String cpf,
        LocalDate dataNascimento,
        int idade,
        String email,
        String telefone,
        boolean ativo,
        ConvenioResponse convenio,
        String numeroCarteirinha
) {

    public static PacienteResponse de(Paciente p) {
        return new PacienteResponse(
                p.getId(),
                p.getNome(),
                p.getCpf(),
                p.getDataNascimento(),
                p.calcularIdade(),
                p.getEmail(),
                p.getTelefone(),
                p.isAtivo(),
                p.getConvenio() == null ? null : ConvenioResponse.de(p.getConvenio()),
                p.getNumeroCarteirinha()
        );
    }
}