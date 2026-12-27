package com.example.qachecker.audit;

import com.example.qachecker.browser.PageScanResult;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Прогоняет все зарегистрированные правила и собирает их находки в один список.
 * Правила сортируются по машинному ключу — порядок находок детерминирован
 * независимо от порядка регистрации бинов.
 */
@Component
public class AuditEngine {

    private final List<AuditRule> rules;

    public AuditEngine(List<AuditRule> rules) {
        this.rules = rules;
    }

    public List<AuditFinding> run(PageScanResult scan) {
        return rules.stream()
                .sorted(Comparator.comparing(AuditRule::key))
                .flatMap(rule -> rule.evaluate(scan).stream())
                .toList();
    }
}