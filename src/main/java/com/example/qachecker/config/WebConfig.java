package com.example.qachecker.config;

import com.example.qachecker.artifacts.ArtifactStore;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Раздача артефактов из файловой системы. Отдаются только две ветки:
 * <ul>
 *   <li>/artifacts/screenshots/** — PNG скриншотов (читаем browser-ом как картинку);</li>
 *   <li>/artifacts/html/** — загруженные HTML-артефакты (рисуем в браузере пользователя;
 *   заголовки безопасности навешивает {@link HtmlArtifactHeadersFilter}).</li>
 * </ul>
 * Прочие файлы корня артефактов наружу не отдаются.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ArtifactStore artifactStore;

    public WebConfig(ArtifactStore artifactStore) {
        this.artifactStore = artifactStore;
    }

    /**
     * Заголовки безопасности для html-артефактов навешиваются фильтром,
     * привязанным к URL-паттерну /artifacts/html/*.
     */
    @Bean
    public FilterRegistrationBean<HtmlArtifactHeadersFilter> htmlArtifactHeadersFilter() {
        FilterRegistrationBean<HtmlArtifactHeadersFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new HtmlArtifactHeadersFilter());
        registration.addUrlPatterns("/artifacts/html/*");
        registration.setName("htmlArtifactHeadersFilter");
        return registration;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/artifacts/screenshots/**")
                .addResourceLocations(childLocation("screenshots"));
        registry.addResourceHandler("/artifacts/html/**")
                .addResourceLocations(childLocation("html"));
    }

    private String childLocation(String child) {
        String location = artifactStore.root().resolve(child).toUri().toString();
        return location.endsWith("/") ? location : location + "/";
    }
}