package com.gerenciador.medico.exception;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.hibernate.query.sqm.PathElementException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.fasterxml.jackson.databind.exc.MismatchedInputException;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ProblemDetail tratarRecursoNaoEncontrado(RecursoNaoEncontradoException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    public ProblemDetail tratarRegraDeNegocio(RegraDeNegocioException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail tratarValidacao(MethodArgumentNotValidException exception) {
        Map<String, String> errors = exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        error -> error.getField(),
                        error -> error.getDefaultMessage(),
                        (first, ignored) -> first,
                        TreeMap::new));
        return camposInvalidos(errors);
    }

    // JSON do corpo com valor de tipo errado: data em formato inválido, enum inexistente, texto em campo numérico...
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail tratarCorpoInvalido(HttpMessageNotReadableException exception) {
        MismatchedInputException causa = buscarCausa(exception, MismatchedInputException.class);
        if (causa != null && !causa.getPath().isEmpty()) {
            String campo = causa.getPath().get(causa.getPath().size() - 1).getFieldName();
            if (campo != null) {
                return camposInvalidos(Map.of(campo, dicaDeFormato(causa.getTargetType())));
            }
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Corpo da requisição inválido: confira se o JSON está bem formado.");
    }

    // Parâmetro da URL com tipo errado: /api/medicos/abc, ?status=XYZ, ?data=2026-13-45...
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail tratarParametroInvalido(MethodArgumentTypeMismatchException exception) {
        return camposInvalidos(Map.of(exception.getName(), dicaDeFormato(exception.getRequiredType())));
    }

    // ?sort= com um campo que não existe na entidade
    @ExceptionHandler({PropertyReferenceException.class, PathElementException.class})
    public ProblemDetail tratarOrdenacaoInvalida(HttpServletRequest request) {
        String[] valores = request.getParameterValues("sort");
        String campos = (valores == null) ? "" : Arrays.stream(valores)
                .map(valor -> valor.split(",")[0])
                .collect(Collectors.joining(", "));
        return camposInvalidos(Map.of("sort", "não é possível ordenar por: " + campos));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail tratarViolacaoDeIntegridade(DataIntegrityViolationException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "A operação viola uma restrição de integridade dos dados.");
    }

    private ProblemDetail camposInvalidos(Map<String, String> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Um ou mais campos são inválidos.");
        problem.setProperty("errors", errors);
        return problem;
    }

    private String dicaDeFormato(Class<?> tipo) {
        if (tipo == null) {
            return "valor inválido";
        }
        if (tipo.isEnum()) {
            return "valor inválido; use um destes: " + Arrays.toString(tipo.getEnumConstants());
        }
        if (tipo == LocalDate.class) {
            return "data inválida; use o formato yyyy-MM-dd";
        }
        if (tipo == LocalDateTime.class) {
            return "data e hora inválidas; use o formato yyyy-MM-ddTHH:mm:ss";
        }
        if (tipo == Boolean.class || tipo == boolean.class) {
            return "deve ser true ou false";
        }
        if (Number.class.isAssignableFrom(tipo) || tipo == long.class || tipo == int.class) {
            return "deve ser um número";
        }
        return "valor inválido";
    }

    private <T extends Throwable> T buscarCausa(Throwable erro, Class<T> tipo) {
        Throwable atual = erro;
        while (atual != null) {
            if (tipo.isInstance(atual)) {
                return tipo.cast(atual);
            }
            atual = atual.getCause();
        }
        return null;
    }
}
