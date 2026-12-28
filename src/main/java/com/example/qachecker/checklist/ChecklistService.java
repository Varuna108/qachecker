package com.example.qachecker.checklist;

import com.example.qachecker.audit.AuditFinding;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD чек-листа + регенерация AUTO-пунктов из находок аудита.
 * Пункты AI/USER при регенерации не трогаются.
 */
@Service
public class ChecklistService {

    private final ChecklistRepository repository;

    public ChecklistService(ChecklistRepository repository) {
        this.repository = repository;
    }

    public List<ChecklistItem> list(long targetId) {
        return repository.findByTarget(targetId);
    }

    /**
     * Пересобирает AUTO-пункты цели из находок аудита. Ровно один пункт на
     * check_key: существующие сохраняются (вместе со своими sort_order и
     * связями в cached_steps/step_results), новым выдаётся следующий
     * sort_order, устаревшие (правило больше ничего не нашло) и дубликаторы
     * одного ключа удаляются. Повторные ключи в цикле находок пропускаются —
     * пункт уже создан/обновлён первой находкой.
     */
    @Transactional
    public void regenerateAuto(long targetId, List<AuditFinding> findings) {
        List<ChecklistItem> existingAuto = repository.findByTarget(targetId).stream()
                .filter(item -> item.origin() == ChecklistOrigin.AUTO && item.checkKey() != null)
                .toList();
        Map<String, ChecklistItem> byKey = new HashMap<>();
        for (ChecklistItem item : existingAuto) {
            if (byKey.putIfAbsent(item.checkKey(), item) != null) {
                // дубликат одного check_key (старые данные до ключевой схемы) —
                // оставляем первый встреченный, остальные удаляем
                repository.delete(item.id());
            }
        }
        int nextOrder = repository.nextSortOrder(targetId);
        Set<String> seenKeys = new HashSet<>();
        for (AuditFinding finding : findings) {
            String rule = finding.rule();
            if (seenKeys.contains(rule)) {
                // повторный ключ — пункт уже создан/обновлён первой находкой
                continue;
            }
            seenKeys.add(rule);
            ChecklistItem existing = byKey.get(rule);
            String category = normalizeCategory(finding.category().name());
            if (existing != null) {
                if (!existing.title().equals(finding.title())
                        || !Objects.equals(existing.expectedResult(), finding.expectedResult())
                        || !category.equals(existing.category())) {
                    repository.updateContent(existing.id(), category, finding.title(), finding.expectedResult());
                }
            } else {
                byKey.put(rule, repository.insert(targetId, ChecklistOrigin.AUTO, category,
                        finding.title(), finding.expectedResult(), rule, nextOrder++));
            }
        }
        for (ChecklistItem item : existingAuto) {
            if (!seenKeys.contains(item.checkKey())) {
                repository.delete(item.id());
            }
        }
    }

    public ChecklistItem addUserItem(long targetId, String title, String expectedResult, String category) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title обязателен");
        }
        return repository.insert(targetId, ChecklistOrigin.USER, normalizeCategory(category),
                title.trim(), expectedResult, null, repository.nextSortOrder(targetId));
    }

    public ChecklistItem require(long id) {
        return repository.findById(id).orElseThrow(() -> new ChecklistItemNotFoundException(id));
    }

    /**
     * Точечная правка пункта; null-аргумент означает «не менять».
     */
    @Transactional
    public ChecklistItem patch(long id, Boolean enabled, String title, String expectedResult) {
        ChecklistItem current = require(id);
        if (enabled != null) {
            repository.setEnabled(id, enabled);
        }
        if (title != null && title.isBlank()) {
            throw new IllegalArgumentException("title не может быть пустой строкой");
        }
        String newTitle = title != null ? title.trim() : current.title();
        String newExpected = expectedResult != null ? expectedResult : current.expectedResult();
        if (!newTitle.equals(current.title()) || !Objects.equals(newExpected, current.expectedResult())) {
            repository.updateContent(id, current.category(), newTitle, newExpected);
        }
        return require(id);
    }

    public void remove(long id) {
        require(id);
        repository.delete(id);
    }

    /**
     * Единый регистр категории: нижний регистр («user» по умолчанию).
     */
    private static String normalizeCategory(String category) {
        return category == null || category.isBlank() ? "user" : category.trim().toLowerCase(Locale.ROOT);
    }
}