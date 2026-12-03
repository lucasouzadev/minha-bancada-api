package io.github.lucasouzadev.minhabancada.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * Libera o front (minha_bancada) para chamar a API do navegador.
 *
 * <p>O CORS roda como filtro antes da chave de admin: assim até a resposta 401 de uma chave errada
 * chega ao front com os cabeçalhos certos, e o front consegue dizer "chave inválida" em vez de "sem rede".
 *
 * <p>Os endereços do front publicado (Vercel, inclusive as prévias de cada branch) já vêm liberados;
 * {@code CORS_ORIGINS} acrescenta outros, separados por vírgula, e aceita {@code *} como curinga.
 */
@Configuration
public class WebConfig {

    /** Front local (Vite dev e preview), o site publicado e as prévias da Vercel. */
    public static final List<String> DEFAULT_ORIGINS = List.of(
            "http://localhost:5173",
            "http://localhost:4173",
            "https://caixas-3d.vercel.app",
            "https://caixas-3d-*-lucasouzadevs-projects.vercel.app");

    private final List<String> origins;

    public WebConfig(@Value("${app.cors.allowed-origins:}") String extraOrigins) {
        List<String> all = new ArrayList<>(DEFAULT_ORIGINS);
        Arrays.stream(extraOrigins.split(","))
                .map(String::strip)
                .map(o -> o.endsWith("/") ? o.substring(0, o.length() - 1) : o)
                .filter(o -> !o.isEmpty() && !all.contains(o))
                .forEach(all::add);
        this.origins = List.copyOf(all);
    }

    public List<String> origins() {
        return origins;
    }

    @Bean
    FilterRegistrationBean<CorsFilter> corsFilter() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOriginPatterns(origins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type", "X-Admin-Key"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        FilterRegistrationBean<CorsFilter> bean = new FilterRegistrationBean<>(new CorsFilter(source));
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return bean;
    }
}
