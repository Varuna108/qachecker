package com.example.qachecker.target;

import com.example.qachecker.artifacts.ArtifactStore;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Приём целей: URL или загруженный .html с дедупликацией по SHA-256 —
 * один и тот же исходник не хранится дважды.
 */
@Service
public class TargetService {

    private final TargetRepository repository;
    private final ArtifactStore artifactStore;

    public TargetService(TargetRepository repository, ArtifactStore artifactStore) {
        this.repository = repository;
        this.artifactStore = artifactStore;
    }

    public Target createFromUrl(String url) {
        String normalized = normalizeUrl(url);
        String sha256 = sha256Hex(normalized.getBytes(StandardCharsets.UTF_8));
        Optional<Target> existing = repository.findBySha256(sha256);
        if (existing.isPresent()) {
            return existing.get();
        }
        return repository.insert(SourceType.URL, normalized, null, null, sha256);
    }

    public Target createFromHtml(String filename, byte[] content) {
        String sha256 = sha256Hex(content);
        Optional<Target> existing = repository.findBySha256(sha256);
        if (existing.isPresent()) {
            return existing.get();
        }
        String artifactPath = artifactStore.saveHtml(htmlExtension(filename), content);
        return repository.insert(SourceType.HTML, null, titleFromFilename(filename), artifactPath, sha256);
    }

    public List<Target> list() {
        return repository.findAll();
    }

    public Target require(long id) {
        return repository.findById(id).orElseThrow(() -> new TargetNotFoundException(id));
    }

    /**
     * Удаляет цель; снапшоты, чек-лист и прогоны уходят каскадом.
     * Артефакты с диска (html-файл и каталог скриншотов) подчищаются
     * best-effort — на ошибке удаления только лог.
     */
    public void delete(long id) {
        Target target = require(id);
        repository.delete(id);
        artifactStore.deleteHtml(target.artifactPath());
        artifactStore.deleteScreenshots(id);
    }

    private static String normalizeUrl(String url) {
        URI uri;
        try {
            uri = URI.create(url == null ? "" : url.trim());
        } catch (IllegalArgumentException e) {
            throw new InvalidTargetException("некорректный url: " + url);
        }
        String scheme = uri.getScheme();
        if ((!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) || uri.getHost() == null) {
            throw new InvalidTargetException("url должен быть абсолютным http/https: " + url);
        }
        return uri.toString();
    }

    private static String htmlExtension(String filename) {
        String lower = filename == null ? "" : filename.toLowerCase();
        if (lower.endsWith(".html")) {
            return "html";
        }
        if (lower.endsWith(".htm")) {
            return "htm";
        }
        throw new InvalidTargetException("загруженный файл должен быть .html или .htm");
    }

    private static String titleFromFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return null;
        }
        int dot = filename.lastIndexOf('.');
        String base = (dot > 0 ? filename.substring(0, dot) : filename).trim();
        return base.isEmpty() ? null : base;
    }

    private static String sha256Hex(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("алгоритм SHA-256 недоступен", e);
        }
    }
}