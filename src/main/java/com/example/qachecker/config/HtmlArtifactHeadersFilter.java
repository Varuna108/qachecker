package com.example.qachecker.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Paths;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Заголовки безопасности для отдаваемых загруженных HTML-артефактов:
 * CSP sandbox запрещает им скрипты, навигацию верхнего уровня и формы,
 * nosniff прижимает контент к объявленному Content-Type.
 *
 * <p>Регистрируется через {@code FilterRegistrationBean} с URL-паттерном
 * {@code /artifacts/html/*} (см. {@link WebConfig}); повторная нормализация
 * пути внутри — защита на случай нетипичного сопоставления паттерна.
 */
public class HtmlArtifactHeadersFilter extends OncePerRequestFilter {

    private static final String HTML_PREFIX = "/artifacts/html/";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (isHtmlArtifactPath(request.getRequestURI())) {
            response.setHeader("Content-Security-Policy", "sandbox");
            response.setHeader("X-Content-Type-Options", "nosniff");
        }
        filterChain.doFilter(request, response);
    }

    private static boolean isHtmlArtifactPath(String uri) {
        if (uri == null) {
            return false;
        }
        String normalized = Paths.get(uri).normalize().toString().replace('\\', '/');
        return normalized.startsWith(HTML_PREFIX);
    }
}