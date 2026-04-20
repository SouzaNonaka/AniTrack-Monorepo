package com.example.anitrack.common.error;

import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<FieldErrorItem> fields = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> new FieldErrorItem(f.getField(), f.getDefaultMessage()))
                .toList();
        ApiError body = ApiError.of(
                HttpStatus.BAD_REQUEST.value(),
                ErrorCode.VALIDATION_ERROR.name(),
                "Payload de requisição inválido",
                request.getRequestURI(),
                fields,
                correlationId(request)
        );
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> handleBusiness(BusinessException ex, HttpServletRequest request) {
        ApiError body = ApiError.of(
                ex.getStatus().value(),
                ex.getCode().name(),
                ex.getMessage(),
                request.getRequestURI(),
                List.of(),
                correlationId(request)
        );
        return ResponseEntity.status(ex.getStatus()).body(body);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingRequestParam(MissingServletRequestParameterException ex, HttpServletRequest request) {
        String message = "O parâmetro '" + ex.getParameterName() + "' é obrigatório.";
        return badRequest(request, message, ex);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String parameterName = ex.getName() != null ? ex.getName() : "desconhecido";
        String message = "Valor inválido para o parâmetro '" + parameterName + "'.";
        return badRequest(request, message, ex);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return badRequest(request, "Payload de requisição inválido.", ex);
    }

    @ExceptionHandler(MissingPathVariableException.class)
    public ResponseEntity<ApiError> handleMissingPathVariable(MissingPathVariableException ex, HttpServletRequest request) {
        String message = "A variável de caminho '" + ex.getVariableName() + "' é obrigatória.";
        return badRequest(request, message, ex);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        String requestPath = request.getRequestURI();
        String cid = correlationId(request);
        log.error(
                "Erro interno não tratado. path={}, correlationId={}, message={}",
                requestPath,
                cid,
                ex.getMessage(),
                ex
        );

        ApiError body = ApiError.of(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                ErrorCode.INTERNAL_ERROR.name(),
                "Erro interno do servidor",
                requestPath,
                List.of(),
                cid
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    private ResponseEntity<ApiError> badRequest(HttpServletRequest request, String message, Exception ex) {
        String requestPath = request.getRequestURI();
        String cid = correlationId(request);
        log.warn(
                "Erro de requisição. path={}, correlationId={}, message={}",
                requestPath,
                cid,
                message,
                ex
        );

        ApiError body = ApiError.of(
                HttpStatus.BAD_REQUEST.value(),
                ErrorCode.BAD_REQUEST.name(),
                message,
                requestPath,
                List.of(),
                cid
        );
        return ResponseEntity.badRequest().body(body);
    }

    private String correlationId(HttpServletRequest request) {
        Object attr = request.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTR);
        if (attr instanceof String value && !value.isBlank()) {
            return value;
        }
        String header = request.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);
        return (header == null || header.isBlank()) ? null : header;
    }
}
