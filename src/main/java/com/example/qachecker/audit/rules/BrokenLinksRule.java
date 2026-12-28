package com.example.qachecker.audit.rules;

import com.example.qachecker.audit.AuditCategory;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditRule;
import com.example.qachecker.audit.AuditSeverity;
import com.example.qachecker.browser.PageScanResult;
import com.example.qachecker.browser.PageScanResult.LinkInfo;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Битые ссылки (HTTP 4xx/5xx) и недостижимые (ошибка сети/таймаут).
 * У групп разные ключи, чтобы заголовки AUTO-пунктов не перезаписывали
 * друг друга на каждом скане.
 */
@Component
public class BrokenLinksRule implements AuditRule {

    /** Ключ группы недостижимых ссылок; отдельный ключ — отдельный AUTO-пункт. */
    static final String UNREACHABLE_KEY = "unreachable-links";
    private static final int LIMIT = 20;

    @Override
    public String key() {
        return "broken-links";
    }

    @Override
    public List<AuditFinding> evaluate(PageScanResult scan) {
        List<AuditFinding> findings = new ArrayList<>();
        scan.links().stream()
                .filter(link -> link.status() != null && link.status() >= 400)
                .limit(LIMIT)
                .forEach(link -> findings.add(toFinding(link)));
        scan.links().stream()
                .filter(link -> link.status() != null && link.status() == -1)
                .limit(LIMIT)
                .forEach(link -> findings.add(toFinding(link)));
        return findings;
    }

    private AuditFinding toFinding(LinkInfo link) {
        boolean unreachable = link.status() == -1;
        String label = link.text().isBlank() ? link.href() : link.text() + " (" + link.href() + ")";
        String message = unreachable
                ? "Ссылка " + label + " недоступна: " + link.statusText()
                : "Ссылка " + label + " вернула HTTP " + link.status();
        return new AuditFinding(
                unreachable ? UNREACHABLE_KEY : key(),
                unreachable ? AuditSeverity.WARNING : AuditSeverity.ERROR,
                AuditCategory.LINKS,
                unreachable ? "Недостижимая ссылка" : "Битая ссылка",
                message,
                "Все ссылки страницы отвечают успешным кодом",
                List.of(link.href()),
                0);
    }
}