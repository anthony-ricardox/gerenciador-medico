package com.gerenciador.medico.exception;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.hibernate.query.PathException;
import org.hibernate.query.sqm.PathElementException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.fasterxml.jackson.databind.exc.MismatchedInputException;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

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

    // ?sort= com um campo que não existe na entidade.
    // O erro pode chegar "embrulhado" num InvalidDataAccessApiUsageException, com o erro
    // de verdade do Hibernate dentro dele. Por isso procuramos a causa.
    @ExceptionHandler({PropertyReferenceException.class, PathElementException.class,
            InvalidDataAccessApiUsageException.class})
    public ResponseEntity<ProblemDetail> tratarOrdenacaoInvalida(Exception exception, HttpServletRequest request) {
        String[] valores = request.getParameterValues("sort");
        boolean erroNaOrdenacao = buscarCausa(exception, PropertyReferenceException.class) != null
                || buscarCausa(exception, PathElementException.class) != null
                || buscarCausa(exception, PathException.class) != null;
        if (valores == null || !erroNaOrdenacao) {
            return tratarErroInesperado(exception); // não é problema de ordenação: é bug nosso
        }
        String campos = Arrays.stream(valores)
                .map(valor -> valor.split(",")[0])
                .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest()
                .body(camposInvalidos(Map.of("sort", "não é possível ordenar por: " + campos)));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail tratarViolacaoDeIntegridade(DataIntegrityViolationException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "A operação viola uma restrição de integridade dos dados.");
    }

    // Erro nos dados que o service descobriu (ex.: fim da vigência antes do início)
    @ExceptionHandler(DadosInvalidosException.class)
    public ProblemDetail tratarDadosInvalidos(DadosInvalidosException exception) {
        return camposInvalidos(Map.of(exception.getCampo(), exception.getMessage()));
    }

    // Outra requisição estava mexendo no mesmo registro e o banco não liberou a trava a tempo
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ProblemDetail tratarConcorrencia(ConcurrencyFailureException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "O registro está sendo alterado por outra requisição. Tente novamente.");
    }

    // Os erros abaixo o próprio Spring gera antes de chegar no controller.
    // Sem estes handlers, eles respondem num formato diferente ({timestamp, error, path}).

    // 404: a rota não existe (ex.: GET /api/medicoss)
    @ExceptionHandler(NoResourceFoundException.class)
    public ProblemDetail tratarRotaInexistente(NoResourceFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                "Rota não encontrada: " + exception.getHttpMethod() + " /" + exception.getResourcePath());
    }

    // 405: a rota existe, mas não aceita esse método (ex.: DELETE /api/medicos/1)
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> tratarMetodoNaoSuportado(HttpRequestMethodNotSupportedException exception) {
        String aceitos = exception.getSupportedMethods() == null
                ? "nenhum"
                : String.join(", ", exception.getSupportedMethods());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.METHOD_NOT_ALLOWED,
                "O método " + exception.getMethod() + " não é aceito nesta rota. Métodos aceitos: " + aceitos);
        // o header "Allow" também informa os métodos aceitos
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).headers(exception.getHeaders()).body(problem);
    }

    // 415: o corpo não veio como JSON (header Content-Type errado ou ausente)
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ProblemDetail> tratarContentTypeInvalido(HttpMediaTypeNotSupportedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Content-Type '" + exception.getContentType() + "' não é aceito. Envie o corpo como application/json.");
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).headers(exception.getHeaders()).body(problem);
    }

    // Qualquer outro erro. Os do Spring (ex.: 406) já vêm com status e ProblemDetail prontos;
    // o resto é bug nosso: registra no log e responde 500 sem expor detalhes internos.
    // Atenção: com este handler, o Spring não procura mais handlers pela CAUSA do erro
    // (erro "embrulhado" cai aqui). Por isso o handler de ordenação trata o embrulho na mão.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> tratarErroInesperado(Exception exception) {
        if (exception instanceof ErrorResponse erroDoSpring) {
            return ResponseEntity.status(erroDoSpring.getStatusCode())
                    .headers(erroDoSpring.getHeaders())
                    .body(erroDoSpring.getBody());
        }
        log.error("Erro inesperado", exception);
        return ResponseEntity.internalServerError().body(ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno inesperado. Tente novamente mais tarde."));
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
