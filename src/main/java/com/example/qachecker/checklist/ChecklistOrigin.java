package com.example.qachecker.checklist;

/**
 * Источник пункта чек-листа: AUTO — из находок аудита,
 * AI — сгенерирован LLM, USER — добавлен вручную пользователем.
 */
public enum ChecklistOrigin {
    AUTO, AI, USER
}