package com.example.qachecker.audit.rules;

import com.example.qachecker.audit.AuditCategory;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditRule;
import com.example.qachecker.audit.AuditSeverity;
import com.example.qachecker.browser.PageScanResult;
import com.example.qachecker.browser.PageScanResult.FieldInfo;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Поля форм без label и без placeholder.
 */
@Component
public class MissingLabelRule implements AuditRule {

    private static final int LIMIT = 20;

    @Override
    public String key() {
        return "missing-label";
    }

    @Override
    public List<AuditFinding> evaluate(PageScanResult scan) {
        return scan.inputs().stream()
                .filter(field -> field.label().isBlank() && field.placeholder().isBlank())
                .limit(LIMIT)
                .map(this::toFinding)
                .toList();
    }

    private AuditFinding toFinding(FieldInfo field) {
        String locator = locatorOf(field);
        return new AuditFinding(
                key(), AuditSeverity.WARNING, AuditCategory.ACCESSIBILITY,
                "Поле без label",
                "Поле <" + field.tag() + " type=\"" + field.type() + "\"> (" + locator
                        + ") не имеет label или placeholder",
                "У всех полей формы есть label или placeholder",
                List.of(locator),
                0);
    }

    /**
     * Локатор поля: #id, затем name, в крайнем случае tag+type — локатор
     * никогда не бывает пустым.
     */
    private static String locatorOf(FieldInfo field) {
        if (!field.id().isBlank()) {
            return "#" + field.id();
        }
        if (!field.name().isBlank()) {
            return field.name();
        }
        return field.tag() + "[type=\"" + field.type() + "\"]";
    }
}