package com.example.qachecker.audit.rules;

import com.example.qachecker.audit.AuditCategory;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditRule;
import com.example.qachecker.audit.AuditSeverity;
import com.example.qachecker.browser.PageScanResult;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Изображения без атрибута alt. Декоративные (aria-hidden/presentation)
 * пропускаются — alt им не нужен.
 */
@Component
public class MissingAltRule implements AuditRule {

    private static final int LIMIT = 20;

    @Override
    public String key() {
        return "missing-alt";
    }

    @Override
    public List<AuditFinding> evaluate(PageScanResult scan) {
        return scan.images().stream()
                .filter(image -> !image.src().isBlank())
                .filter(image -> !image.hasAlt())
                .filter(image -> !image.ariaHidden())
                .limit(LIMIT)
                .map(image -> new AuditFinding(
                        key(), AuditSeverity.WARNING, AuditCategory.ACCESSIBILITY,
                        "Изображение без alt",
                        "Изображение '" + image.src() + "' не имеет атрибута alt",
                        "У всех изображений есть атрибут alt",
                        List.of(image.src()),
                        0))
                .toList();
    }
}