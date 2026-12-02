package com.gerenciador.medico.validation;

import java.time.LocalDate;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class DataDeNascimentoValidator implements ConstraintValidator<DataDeNascimento, LocalDate> {

    private static final int IDADE_MAXIMA = 130;

    @Override
    public boolean isValid(LocalDate data, ConstraintValidatorContext context) {
        if (data == null) {
            return true; // quem cuida do "é obrigatório" é o @NotNull
        }

        LocalDate hoje = LocalDate.now();
        if (data.isAfter(hoje)) {
            return recusar(context, "não pode ser uma data no futuro");
        }
        if (data.isBefore(hoje.minusYears(IDADE_MAXIMA))) {
            return recusar(context, "não pode ser de mais de " + IDADE_MAXIMA + " anos atrás");
        }
        return true;
    }

    // troca a mensagem padrão por uma que explica exatamente o que está errado
    private boolean recusar(ConstraintValidatorContext context, String mensagem) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(mensagem).addConstraintViolation();
        return false;
    }
}
