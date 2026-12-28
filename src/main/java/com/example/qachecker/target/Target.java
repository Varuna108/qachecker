package com.example.qachecker.target;

import java.time.Instant;

/**
 * Цель проверки: URL или загруженный HTML.
 * SHA-256 исходника (строка URL либо байты файла) используется для дедупликации.
 */
public record Target(
        Long id,
        SourceType sourceType,
        String url,
        String title,
        String artifactPath,
        String sha256,
        ScanStatus scanStatus,
        Instant lastScannedAt,
        Instant lastAttemptAt,
        String lastError,
        Instant createdAt) {

    /**
     * Выполнялось ли сканирование (снапшот + аудит).
     */
    public boolean isScanned() {
        return scanStatus == ScanStatus.SCANNED;
    }
}