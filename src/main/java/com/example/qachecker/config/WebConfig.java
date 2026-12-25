package com.example.qachecker.config;

import com.example.qachecker.artifacts.ArtifactStore;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Раздача артефактов (скриншоты, загруженный html) из файловой системы
 * по URL /artifacts/**.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ArtifactStore artifactStore;

    public WebConfig(ArtifactStore artifactStore) {
        this.artifactStore = artifactStore;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = artifactStore.root().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/artifacts/**")
                .addResourceLocations(location);
    }
}