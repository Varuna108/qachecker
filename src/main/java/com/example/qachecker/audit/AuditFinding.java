package com.example.qachecker.audit;

import java.util.List;

/**
 * Одна находка правила аудита. Каждая находка становится пунктом чек-листа
 * с origin=AUTO и строкой в audit_findings. evidence — список строк
 * (улика), сериализуется в jsonb.
 */
public record AuditFinding(
        String rule,
        AuditSeverity severity,
        AuditCategory category,
        String title,
        String message,
        String expectedResult,
        List<String> evidence,
        int truncatedCount) {
}