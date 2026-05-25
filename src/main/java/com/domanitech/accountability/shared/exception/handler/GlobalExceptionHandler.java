package com.domanitech.accountability.shared.exception.handler;

import com.domanitech.accountability.shared.exception.base.BusinessException;
import com.domanitech.accountability.shared.exception.error.ErrorResponse;
import com.domanitech.accountability.shared.exception.http.BadRequestException;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.ForbiddenException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

/**
 * Tratador global de exceções para todos os controllers REST da aplicação.
 * Converte exceções de negócio em respostas HTTP padronizadas com {@link ErrorResponse},
 * sem expor detalhes técnicos internos para erros inesperados.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Trata exceções de negócio derivadas de {@link BusinessException}, mapeando cada
     * subtipo para o código HTTP correto (404, 409, 403, 400 ou 401).
     *
     * @param ex      exceção de negócio lançada
     * @param request requisição HTTP em curso
     * @return resposta padronizada com o código e mensagem de erro
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBaseException(BusinessException ex, HttpServletRequest request
    ) {
        HttpStatus status = resolveStatus(ex);

        ErrorResponse response = new ErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                ex.getMessage(),
                request.getRequestURI()
        );
        return new ResponseEntity<>(response, status);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .findFirst()
                .orElse(ex.getMessage());

        ErrorResponse response = new ErrorResponse(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                message,
                request.getRequestURI()
        );

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        ErrorResponse response = new ErrorResponse(
                Instant.now(),
                HttpStatus.UNAUTHORIZED.value(),
                "Unauthorized",
                "Credenciais inválidas",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        ErrorResponse response = new ErrorResponse(
                Instant.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal Server Error",
                "Ocorreu um erro inesperado. Tente novamente mais tarde.",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    private HttpStatus resolveStatus(BusinessException ex) {
        if (ex instanceof ConflictException.UnauthorizedException) return HttpStatus.UNAUTHORIZED;
        if (ex instanceof NotFoundException)                        return HttpStatus.NOT_FOUND;
        if (ex instanceof ConflictException)                        return HttpStatus.CONFLICT;
        if (ex instanceof ForbiddenException)                       return HttpStatus.FORBIDDEN;
        if (ex instanceof BadRequestException)                      return HttpStatus.BAD_REQUEST;
        return HttpStatus.BAD_REQUEST;
    }
}
