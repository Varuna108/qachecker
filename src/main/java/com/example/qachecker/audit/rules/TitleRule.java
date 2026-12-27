package com.example.qachecker.audit.rules;

import com.example.qachecker.audit.AuditCategory;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditRule;
import com.example.qachecker.audit.AuditSeverity;
import com.example.qachecker.browser.PageScanResult;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Структура страницы: непустой title.
 */
@Component
public class TitleRule implements AuditRule {

    @Override
    public String key() {
        return "title";
    }

    @Override
    public List<AuditFinding> evaluate(PageScanResult scan) {
        String title = scan.title();
        if (title != null && !title.isBlank()) {
            return List.of();
        }
        return List.of(new AuditFinding(
                key(), AuditSeverity.WARNING, AuditCategory.STRUCTURE,
                "Пустой title страницы",
                "Элемент <title> пуст или отсутствует",
                "У страницы есть непустой <title>",
                List.of(),
                0));
    }
}