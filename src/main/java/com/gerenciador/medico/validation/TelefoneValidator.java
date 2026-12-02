package com.gerenciador.medico.validation;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TelefoneValidator implements ConstraintValidator<Telefone, String> {

    private static final Pattern CARACTERES_PERMITIDOS = Pattern.compile("\\+?[\\d\\s()-]+");
    private static final int MINIMO_DE_DIGITOS = 8;
    private static final int MAXIMO_DE_DIGITOS = 13;

    @Override
    public boolean isValid(String telefone, ConstraintValidatorContext context) {
        if (telefone == null || telefone.isBlank()) {
            return true; // telefone é opcional
        }
        if (!CARACTERES_PERMITIDOS.matcher(telefone.trim()).matches()) {
            return false;
        }
        long digitos = telefone.chars().filter(Character::isDigit).count();
        return digitos >= MINIMO_DE_DIGITOS && digitos <= MAXIMO_DE_DIGITOS;
    }
}
