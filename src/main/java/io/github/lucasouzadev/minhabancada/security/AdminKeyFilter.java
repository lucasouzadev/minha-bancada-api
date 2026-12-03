package io.github.lucasouzadev.minhabancada.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Protege as rotas que gravam (POST, PUT, PATCH, DELETE em /api/**) com uma chave de admin
 * enviada no cabeçalho {@value #HEADER}. A leitura continua aberta.
 *
 * <p>Sem chave configurada (variável ADMIN_KEY vazia), a gravação fica desligada: é mais seguro
 * esquecer de configurar e não conseguir gravar do que esquecer e deixar a API aberta.
 */
@Component
public class AdminKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Admin-Key";
    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private static final Logger log = LoggerFactory.getLogger(AdminKeyFilter.class);

    private final byte[] adminKey;

    public AdminKeyFilter(@Value("${app.admin-key:}") String adminKey) {
        this.adminKey = adminKey == null ? new byte[0] : adminKey.strip().getBytes(StandardCharsets.UTF_8);
        if (this.adminKey.length == 0) {
            log.warn("ADMIN_KEY não configurada: as rotas que gravam vão responder 503.");
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !path.startsWith("/api/") || READ_METHODS.contains(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (adminKey.length == 0) {
            reject(response, HttpStatus.SERVICE_UNAVAILABLE, "Gravação desligada",
                    "O servidor está sem chave de admin (ADMIN_KEY), então só aceita leitura.");
            return;
        }
        String sent = request.getHeader(HEADER);
        if (sent == null || !MessageDigest.isEqual(adminKey, sent.strip().getBytes(StandardCharsets.UTF_8))) {
            response.setHeader("WWW-Authenticate", "ApiKey header=\"" + HEADER + "\"");
            reject(response, HttpStatus.UNAUTHORIZED, "Chave de admin inválida",
                    "Para gravar, mande a chave de admin no cabeçalho " + HEADER + ".");
            return;
        }
        chain.doFilter(request, response);
    }

    private static void reject(HttpServletResponse response, HttpStatus status, String title, String detail)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + title + "\",\"status\":"
                + status.value() + ",\"detail\":\"" + detail + "\"}");
    }
}
