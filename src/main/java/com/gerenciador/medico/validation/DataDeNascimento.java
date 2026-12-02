package com.gerenciador.medico.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

// Data de nascimento válida: pode ser hoje (recém-nascido), mas não no futuro
// e nem de mais de 130 anos atrás.
@Documented
@Constraint(validatedBy = DataDeNascimentoValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DataDeNascimento {

    String message() default "data de nascimento inválida";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
