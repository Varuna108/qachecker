package com.example.qachecker.audit;

/**
 * Одна находка правила аудита. Каждая находка становится
 * пунктом чек-листа с origin=AUTO.
 */
public record AuditFinding(
        String rule,
        AuditSeverity severity,
        AuditCategory category,
        String title,
        String message,
        String expectedResult,
        String evidence) {
}