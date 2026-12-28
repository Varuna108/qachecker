package com.example.qachecker.audit;

/**
 * Строка audit_findings для конкретного снапшота (evidence — уже JSON-текст).
 */
public record AuditFindingRow(
        long id,
        long snapshotId,
        String ruleKey,
        AuditSeverity severity,
        AuditCategory category,
        String title,
        String message,
        String evidenceJson,
        int truncatedCount) {
}