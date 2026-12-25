package com.example.qachecker.checklist;

import java.time.Instant;

/**
 * Пункт чек-листа: проверка, которую выполняет runner или ревьюит пользователь.
 */
public record ChecklistItem(
        Long id,
        Long targetId,
        ChecklistOrigin origin,
        String category,
        String title,
        String expectedResult,
        String checkKey,
        boolean enabled,
        int sortOrder,
        Instant createdAt) {
}