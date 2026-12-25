package com.example.qachecker.scan;

import java.time.Instant;

/**
 * Снимок структуры страницы на момент сканирования
 * (ARIA-дерево + путь к скриншоту).
 */
public record Snapshot(
        Long id,
        Long targetId,
        String ariaTreeJson,
        String viewport,
        String screenshotPath,
        Instant capturedAt) {
}