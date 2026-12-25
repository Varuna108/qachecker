package com.example.qachecker.checklist;

import com.example.qachecker.audit.AuditFinding;
import java.util.List;
import java.util.Objects;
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
     * Пересобирает AUTO-пункты цели из находок аудита.
     */
    @Transactional
    public void regenerateAuto(long targetId, List<AuditFinding> findings) {
        repository.deleteAutoByTarget(targetId);
        int order = 0;
        for (AuditFinding finding : findings) {
            repository.insert(targetId, ChecklistOrigin.AUTO, finding.category().name(),
                    finding.title(), finding.expectedResult(), finding.rule(), order++);
        }
    }

    public ChecklistItem addUserItem(long targetId, String title, String expectedResult, String category) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title обязателен");
        }
        String resolvedCategory = (category == null || category.isBlank()) ? "user" : category.trim();
        int sortOrder = repository.findByTarget(targetId).size();
        return repository.insert(targetId, ChecklistOrigin.USER, resolvedCategory,
                title.trim(), expectedResult, null, sortOrder);
    }

    public ChecklistItem require(long id) {
        return repository.findById(id).orElseThrow(() -> new ChecklistItemNotFoundException(id));
    }

    /**
     * Точечная правка пункта; null-аргумент означает «не менять».
     */
    public ChecklistItem patch(long id, Boolean enabled, String title, String expectedResult) {
        ChecklistItem current = require(id);
        if (enabled != null) {
            repository.setEnabled(id, enabled);
        }
        String newTitle = title != null ? title.trim() : current.title();
        String newExpected = expectedResult != null ? expectedResult : current.expectedResult();
        if (!newTitle.equals(current.title()) || !Objects.equals(newExpected, current.expectedResult())) {
            repository.updateContent(id, newTitle, newExpected);
        }
        return require(id);
    }

    public void remove(long id) {
        require(id);
        repository.delete(id);
    }
}