package com.example.qachecker.audit.rules;

import com.example.qachecker.audit.AuditCategory;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditRule;
import com.example.qachecker.audit.AuditSeverity;
import com.example.qachecker.browser.PageScanResult;
import com.example.qachecker.browser.PageScanResult.LinkInfo;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Битые ссылки (HTTP 4xx/5xx) и недостижимые (ошибка сети/таймаут).
 */
@Component
public class BrokenLinksRule implements AuditRule {

    private static final int LIMIT = 20;

    @Override
    public String key() {
        return "broken-links";
    }

    @Override
    public List<AuditFinding> evaluate(PageScanResult scan) {
        return scan.links().stream()
                .filter(link -> link.status() != null && (link.status() >= 400 || link.status() == -1))
                .limit(LIMIT)
                .map(this::toFinding)
                .toList();
    }

    private AuditFinding toFinding(LinkInfo link) {
        boolean unreachable = link.status() == -1;
        String label = link.text().isBlank() ? link.href() : link.text() + " (" + link.href() + ")";
        String message = unreachable
                ? "Ссылка " + label + " недоступна: " + link.statusText()
                : "Ссылка " + label + " вернула HTTP " + link.status();
        return new AuditFinding(
                key(),
                unreachable ? AuditSeverity.WARNING : AuditSeverity.ERROR,
                AuditCategory.LINKS,
                unreachable ? "Недостижимая ссылка" : "Битая ссылка",
                message,
                "Все ссылки страницы отвечают успешным кодом",
                List.of(link.href()),
                0);
    }
}