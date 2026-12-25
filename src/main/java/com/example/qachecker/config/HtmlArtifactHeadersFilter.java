package com.example.qachecker.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Заголовки безопасности для отдаваемых загруженных HTML-артефактов:
 * CSP sandbox запрещает им скрипты, навигацию верхнего уровня и формы,
 * nosniff прижимает контент к объявленному Content-Type.
 */
@Component
public class HtmlArtifactHeadersFilter extends OncePerRequestFilter {

    private static final String HTML_PREFIX = "/artifacts/html/";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (request.getRequestURI().startsWith(HTML_PREFIX)) {
            response.setHeader("Content-Security-Policy", "sandbox");
            response.setHeader("X-Content-Type-Options", "nosniff");
        }
        filterChain.doFilter(request, response);
    }
}