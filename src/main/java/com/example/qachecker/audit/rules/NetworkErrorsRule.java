package com.example.qachecker.audit.rules;

import com.example.qachecker.audit.AuditCategory;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditRule;
import com.example.qachecker.audit.AuditSeverity;
import com.example.qachecker.browser.PageScanResult;
import com.example.qachecker.browser.PageScanResult.NetworkEntry;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Сетевые ошибки: ответы 4xx/5xx и упавшие запросы.
 */
@Component
public class NetworkErrorsRule implements AuditRule {

    private static final int EVIDENCE_LIMIT = 10;

    @Override
    public String key() {
        return "network-errors";
    }

    @Override
    public List<AuditFinding> evaluate(PageScanResult scan) {
        List<NetworkEntry> errors = scan.networkEntries().stream()
                .filter(entry -> entry.status() >= 400 || (entry.status() == -1 && entry.failure() != null))
                .toList();
        if (errors.isEmpty()) {
            return List.of();
        }
        String evidence = errors.stream()
                .limit(EVIDENCE_LIMIT)
                .map(NetworkErrorsRule::describe)
                .collect(Collectors.joining(System.lineSeparator()));
        return List.of(new AuditFinding(
                key(), AuditSeverity.ERROR, AuditCategory.NETWORK,
                "Сетевые ошибки на странице",
                errors.size() + " упавших запросов или ответов 4xx/5xx",
                "Нет ответов 4xx/5xx и упавших запросов при загрузке страницы",
                evidence));
    }

    private static String describe(NetworkEntry entry) {
        String target = entry.method() + " " + entry.url();
        if (entry.status() >= 400) {
            return "- " + target + " -> HTTP " + entry.status();
        }
        return "- " + target + " -> failed: " + entry.failure();
    }
}