package com.domanitech.accountability.modules.identity.authentication.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Ponto de entrada de autenticação que intercepta tentativas de acesso não autorizadas e retorna
 * uma resposta JSON padronizada com status HTTP 401, evitando redirecionamentos indesejados.
 */
@Component
public class AuthEntryPointJwt implements AuthenticationEntryPoint {

    /**
     * Trata requisições não autenticadas retornando um corpo JSON com detalhes do erro 401.
     *
     * @param request       a requisição HTTP que originou a falha de autenticação
     * @param response      a resposta HTTP onde o erro será escrito
     * @param authException a exceção de autenticação lançada pelo Spring Security
     * @throws IOException      em caso de erro ao escrever a resposta
     * @throws ServletException em caso de erro de servlet
     */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException, ServletException {

        response.setContentType("application/json");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now());
        body.put("status", 401);
        body.put("error", "Unauthorized");
        body.put("message", authException.getMessage());
        body.put("path", request.getServletPath());

        new ObjectMapper().writeValue(response.getOutputStream(), body);
    }
}