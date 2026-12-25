package com.example.qachecker.artifacts;

import com.example.qachecker.config.AppProperties;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Файловое хранилище артефактов: загруженные .html-файлы, скриншоты, трейсы.
 * В БД хранятся пути относительно корня; на диске — UUID-имена
 * (защита от path traversal).
 */
@Component
public class ArtifactStore {

    private final Path root;

    public ArtifactStore(AppProperties props) {
        this.root = Path.of(props.getArtifactsDir()).toAbsolutePath().normalize();
    }

    /**
     * Корневый каталог артефактов (абсолютный путь).
     */
    public Path root() {
        return root;
    }

    /**
     * Сохраняет загруженный HTML-файл, возвращает путь относительно корня.
     */
    public String saveHtml(String extension, byte[] content) {
        String name = UUID.randomUUID() + "." + extension;
        Path dir = root.resolve("html");
        Path file = dir.resolve(name);
        try {
            Files.createDirectories(dir);
            Files.write(file, content);
        } catch (IOException e) {
            throw new UncheckedIOException("не удалось сохранить html-артефакт: " + file, e);
        }
        return relativize(file);
    }

    /**
     * Каталог скриншотов сканирования/прогона конкретной цели.
     */
    public Path screenshotsDir(long targetId) {
        Path dir = root.resolve("screenshots").resolve("target-" + targetId);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("не удалось создать каталог скриншотов: " + dir, e);
        }
        return dir;
    }

    /**
     * Разрешает относительный путь из БД в абсолютный, с защитой от traversal.
     */
    public Path resolve(String relativePath) {
        Path resolved = root.resolve(relativePath).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("путь артефакта вне корня: " + relativePath);
        }
        return resolved;
    }

    /**
     * file:// URI артефакта HTML (для открытия в браузере).
     */
    public String toFileUri(String relativePath) {
        return resolve(relativePath).toUri().toString();
    }

    /**
     * Путь артефакта относительно корня (для хранения в БД и отдачі по HTTP).
     */
    public String relativize(Path absolute) {
        // на Windows relativize отдаёт '\' — нормализуем в '/' для БД и URL
        return root.relativize(absolute).toString().replace('\\', '/');
    }
}