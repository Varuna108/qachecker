package com.example.qachecker.audit.rules;

import com.example.qachecker.audit.AuditCategory;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditRule;
import com.example.qachecker.audit.AuditSeverity;
import com.example.qachecker.browser.PageScanResult;
import com.example.qachecker.browser.PageScanResult.ConsoleEntry;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * JS-ошибки в консоли во время загрузки страницы (включая pageerror —
 * необработанное исключение в рантайме).
 */
@Component
public class ConsoleErrorsRule implements AuditRule {

    private static final int EVIDENCE_LIMIT = 10;

    @Override
    public String key() {
        return "console-errors";
    }

    @Override
    public List<AuditFinding> evaluate(PageScanResult scan) {
        List<ConsoleEntry> errors = scan.consoleEntries().stream()
                .filter(entry -> "error".equalsIgnoreCase(entry.kind())
                        || "pageerror".equalsIgnoreCase(entry.kind()))
                .toList();
        if (errors.isEmpty()) {
            return List.of();
        }
        List<String> evidence = errors.stream()
                .limit(EVIDENCE_LIMIT)
                .map(ConsoleErrorsRule::describe)
                .toList();
        return List.of(new AuditFinding(
                key(), AuditSeverity.ERROR, AuditCategory.CONSOLE,
                "JS-ошибки в консоли",
                errors.size() + " ошибок в консоли (error/pageerror)",
                "В консоли нет ошибок типа 'error'/'pageerror' при загрузке страницы",
                evidence,
                Math.max(0, errors.size() - evidence.size())));
    }

    private static String describe(ConsoleEntry entry) {
        return "pageerror".equalsIgnoreCase(entry.kind()) ? "pageerror: " + entry.text() : entry.text();
    }
}