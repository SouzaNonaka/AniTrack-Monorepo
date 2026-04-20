package com.example.anitrack.infrastructure.security;

import com.example.anitrack.common.error.ApiError;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.infrastructure.web.CorrelationIdFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException)
            throws IOException, ServletException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiError body = ApiError.of(
                HttpServletResponse.SC_FORBIDDEN,
                ErrorCode.FORBIDDEN.name(),
                "Acesso negado",
                request.getRequestURI(),
                List.of(),
                correlationId(request)
        );
        objectMapper.writeValue(response.getOutputStream(), body);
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
