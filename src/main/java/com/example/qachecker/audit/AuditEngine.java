package com.example.qachecker.audit;

import com.example.qachecker.browser.PageScanResult;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Прогоняет все зарегистрированные правила и собирает их находки в один список.
 */
@Component
public class AuditEngine {

    private final List<AuditRule> rules;

    public AuditEngine(List<AuditRule> rules) {
        this.rules = rules;
    }

    public List<AuditFinding> run(PageScanResult scan) {
        return rules.stream()
                .flatMap(rule -> rule.evaluate(scan).stream())
                .toList();
    }
}