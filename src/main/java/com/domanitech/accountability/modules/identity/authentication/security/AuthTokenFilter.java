package com.domanitech.accountability.modules.identity.authentication.security;

import com.domanitech.accountability.modules.identity.authentication.service.CustomUserDetailsService;
import com.domanitech.accountability.modules.identity.authentication.service.TokenBlacklistService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtro de segurança executado uma vez por requisição responsável por extrair, validar e processar
 * o access token JWT do cabeçalho {@code Authorization}, populando o contexto de segurança do Spring
 * quando o token for válido e não estiver na blacklist.
 */
@Component
@RequiredArgsConstructor
public class AuthTokenFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final TokenBlacklistService blacklistService;

    /**
     * Intercepta cada requisição HTTP, extrai o token JWT do cabeçalho {@code Authorization},
     * valida-o e, se válido, autentica o usuário no contexto de segurança.
     *
     * @param request     a requisição HTTP recebida
     * @param response    a resposta HTTP a ser enviada
     * @param filterChain a cadeia de filtros a ser continuada após o processamento
     * @throws ServletException em caso de erro de servlet
     * @throws IOException      em caso de erro de I/O
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String jwt = parseJwt(request);

        if (jwt != null && jwtUtil.validateAccessToken(jwt) && !blacklistService.isBlacklisted(jwt)) {

            String email = jwtUtil.extractEmailFromAccessToken(jwt);

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(email);

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }

    private String parseJwt(HttpServletRequest request) {

        String headerAuth = request.getHeader("Authorization");

        if (headerAuth != null && headerAuth.startsWith("Bearer ")) {
            return headerAuth.substring(7);
        }

        return null;
    }
}