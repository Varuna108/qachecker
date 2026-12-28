package com.example.qachecker.audit.rules;

import com.example.qachecker.audit.AuditCategory;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditRule;
import com.example.qachecker.audit.AuditSeverity;
import com.example.qachecker.browser.PageScanResult;
import com.example.qachecker.browser.PageScanResult.NetworkEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Сетевые ошибки: упавшие запросы и ответы 4xx/5xx. Коды 401/403/429
 * отделены в WARNING — это чаще авторизация или rate-limit, а не поломка.
 * Отменённые запросы (net::ERR_ABORTED) шумом не считаются.
 */
@Component
public class NetworkErrorsRule implements AuditRule {

    /** Ключ WARNING-находки (401/403/429); отдельный ключ — отдельный AUTO-пункт. */
    static final String AUTH_KEY = "network-errors-auth";
    private static final Set<Integer> AUTH_LIKE_STATUSES = Set.of(401, 403, 429);
    private static final int EVIDENCE_LIMIT = 10;

    @Override
    public String key() {
        return "network-errors";
    }

    @Override
    public List<AuditFinding> evaluate(PageScanResult scan) {
        List<NetworkEntry> failures = scan.networkEntries().stream()
                .filter(entry -> entry.status() >= 400 || (entry.status() == -1 && entry.failure() != null))
                .filter(entry -> !aborted(entry))
                .toList();
        List<NetworkEntry> hardErrors = failures.stream()
                .filter(entry -> entry.status() < 400 || !AUTH_LIKE_STATUSES.contains(entry.status()))
                .toList();
        List<NetworkEntry> authLikeErrors = failures.stream()
                .filter(entry -> entry.status() >= 400 && AUTH_LIKE_STATUSES.contains(entry.status()))
                .toList();
        List<AuditFinding> findings = new ArrayList<>();
        if (!hardErrors.isEmpty()) {
            findings.add(toFinding(key(), AuditSeverity.ERROR, hardErrors,
                    "Сетевые ошибки на странице",
                    hardErrors.size() + " упавших запросов или ответов 4xx/5xx",
                    "Нет ответов 4xx/5xx и упавших запросов при загрузке страницы"));
        }
        if (!authLikeErrors.isEmpty()) {
            findings.add(toFinding(AUTH_KEY, AuditSeverity.WARNING, authLikeErrors,
                    "Ошибки 401/403/429 (авторизация или лимит)",
                    authLikeErrors.size() + " ответов 401/403/429 — возможно, нужна авторизация или сработал rate-limit",
                    "Нет ответов 401/403/429 при загрузке страницы"));
        }
        return findings;
    }

    /**
     * Отменённый запрос (переход/отмена загрузки) — не ошибка страницы.
     */
    private static boolean aborted(NetworkEntry entry) {
        return entry.status() == -1 && entry.failure() != null && entry.failure().contains("ERR_ABORTED");
    }

    private AuditFinding toFinding(String rule, AuditSeverity severity, List<NetworkEntry> errors,
            String title, String message, String expectedResult) {
        List<String> evidence = errors.stream()
                .limit(EVIDENCE_LIMIT)
                .map(NetworkErrorsRule::describe)
                .toList();
        return new AuditFinding(rule, severity, AuditCategory.NETWORK, title, message, expectedResult,
                evidence, Math.max(0, errors.size() - evidence.size()));
    }

    private static String describe(NetworkEntry entry) {
        String target = entry.method() + " " + entry.url();
        if (entry.status() >= 400) {
            return target + " -> HTTP " + entry.status();
        }
        return target + " -> failed: " + entry.failure();
    }
}