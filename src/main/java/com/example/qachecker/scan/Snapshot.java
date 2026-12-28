package com.example.qachecker.scan;

import java.time.Instant;

/**
 * Снимок структуры страницы на момент сканирования: ARIA-дерево, скриншоты
 * desktop/mobile, финальный URL, метрики и сырые записи консоли/сети.
 */
public record Snapshot(
        Long id,
        Long targetId,
        String ariaTreeJson,
        String viewport,
        String mobileViewport,
        String screenshotPath,
        String mobileScreenshotPath,
        String finalUrl,
        Integer durationMs,
        String pageTitle,
        String consoleEntriesJson,
        String networkEntriesJson,
        Instant capturedAt) {
}