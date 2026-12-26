package com.example.qachecker.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Заголовки безопасности для отдаваемых загруженных HTML-артефактов:
 * CSP sandbox запрещает им скрипты, навигацию верхнего уровня и формы,
 * nosniff прижимает контент к объявленному Content-Type.
 *
 * <p>Регистрируется через {@code FilterRegistrationBean} строго на
 * {@code /artifacts/html/*} (см. {@link WebConfig}), поэтому здесь нет
 * повторной проверки пути: сырой URI обходился бы через %68tml и ;param,
 * а нормализация Paths.get() на Windows падает на InvalidPathException.
 */
public class HtmlArtifactHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        response.setHeader("Content-Security-Policy", "sandbox");
        response.setHeader("X-Content-Type-Options", "nosniff");
        filterChain.doFilter(request, response);
    }
}