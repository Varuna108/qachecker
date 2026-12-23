package com.example.qachecker.audit;

import com.example.qachecker.browser.PageScanResult;
import java.util.List;

/**
 * Один детерминированный шаг проверки, применяемый к результату сканирования
 * (без участия ИИ). Реализации — бины Spring и автоматически собираются в AuditEngine.
 */
public interface AuditRule {

    /**
     * Машинный ключ правила (например, "console-errors").
     */
    String key();

    /**
     * Находки, полученные этим правилом (возможно, пустые).
     */
    List<AuditFinding> evaluate(PageScanResult scan);
}