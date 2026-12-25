package com.example.qachecker.scan;

import com.example.qachecker.audit.AuditFinding;
import java.util.List;

/**
 * Результат сканирования цели: снапшот, находки аудита, пути скриншотов.
 */
public record ScanOutcome(
        long targetId,
        long snapshotId,
        String title,
        long durationMs,
        String screenshotDesktop,
        String screenshotMobile,
        List<AuditFinding> findings) {
}