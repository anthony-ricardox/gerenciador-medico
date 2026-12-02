package com.gerenciador.medico.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

// Telefone opcional. Se vier, precisa ter de 8 a 13 dígitos e só pode usar
// números, espaço, parênteses, hífen e + (ex.: 11987654321, (11) 98765-4321, +55 11 98765-4321).
@Documented
@Constraint(validatedBy = TelefoneValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Telefone {

    String message() default "formato inválido; use números com DDD, ex.: (11) 98765-4321";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
