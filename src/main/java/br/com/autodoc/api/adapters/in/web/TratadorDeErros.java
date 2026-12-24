package br.com.autodoc.api.adapters.in.web;

import br.com.autodoc.api.adapters.in.web.dto.DadosExtraidosDTO;
import br.com.autodoc.api.application.domain.exceptions.CredenciaisInvalidasException;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.domain.exceptions.RevisaoNecessariaException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Map;
import java.util.Objects;

import static org.springframework.http.HttpStatus.*;

/**
 * Todo erro da API sai no mesmo formato (ProblemDetail, RFC 9457).
 *
 * Estende o ResponseEntityExceptionHandler para que os erros do próprio Spring MVC
 * (JSON malformado, parâmetro com tipo errado, rota inexistente...) continuem com o status certo (4xx),
 * em vez de caírem no handler genérico de Exception e virarem 500.
 */
@Slf4j
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    // 400: o @Valid do DTO falhou. Sobrescreve o método da classe-mãe para usar o nosso formato, com a lista de campos.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        ProblemDetail problema = problema(BAD_REQUEST, "Dados inválidos", "Um ou mais campos estão inválidos");
        problema.setProperty("campos", ex.getFieldErrors().stream()
                .map(erro -> Map.of(
                        "campo", erro.getField(),
                        "mensagem", Objects.requireNonNullElse(erro.getDefaultMessage(), "Valor inválido")))
                .toList());
        return ResponseEntity.badRequest().body(problema);
    }

    // 401: e-mail ou senha errados no login
    @ExceptionHandler(CredenciaisInvalidasException.class)
    ProblemDetail credenciaisInvalidas(CredenciaisInvalidasException ex) {
        return problema(UNAUTHORIZED, "Não autorizado", ex.getMessage());
    }

    // 403: logado, mas sem o perfil exigido (@PreAuthorize). Sem este handler, cairia no genérico e viraria 500.
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail acessoNegado(AccessDeniedException ex) {
        return problema(FORBIDDEN, "Acesso negado", "Você não tem permissão para esta operação");
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException ex) {
        return problema(NOT_FOUND, "Não encontrado", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflito(DataIntegrityViolationException ex) {
        return problema(CONFLICT, "Conflito", "Já existe um registro com esses dados");
    }

    @ExceptionHandler(RegraNegocioException.class)
    ProblemDetail regraDeNegocio(RegraNegocioException ex) {
        return problema(UNPROCESSABLE_ENTITY, "Regra de negócio", ex.getMessage());
    }

    // 422 com os dados lidos: o front abre o formulário de conferência sem precisar ler o documento de novo
    @ExceptionHandler(RevisaoNecessariaException.class)
    ProblemDetail revisaoNecessaria(RevisaoNecessariaException ex) {
        ProblemDetail problema = problema(UNPROCESSABLE_ENTITY, "Revisão necessária", ex.getMessage());
        problema.setProperty("camposParaRevisar", ex.getCamposParaRevisar());
        problema.setProperty("dadosLidos", DadosExtraidosDTO.de(ex.getDadosLidos()));
        return problema;
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception ex) {
        log.error("Erro inesperado", ex);   // o detalhe fica SÓ no log
        return problema(INTERNAL_SERVER_ERROR, "Erro inesperado", "Ocorreu um erro. Tente novamente.");
    }

    private ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        return problema;
    }
}
