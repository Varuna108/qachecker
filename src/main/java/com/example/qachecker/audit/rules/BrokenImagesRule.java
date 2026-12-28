package com.example.qachecker.audit.rules;

import com.example.qachecker.audit.AuditCategory;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditRule;
import com.example.qachecker.audit.AuditSeverity;
import com.example.qachecker.browser.PageScanResult;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Изображения, которые не загрузились или имеют нулевые размеры.
 * Lazy-грузящиеся (могут ещё не догружаться) пропускаются; декоративные
 * (aria-hidden/presentation/none) намеренно не отсеиваются — битая картинка
 * остаётся битой даже если спрятана.
 */
@Component
public class BrokenImagesRule implements AuditRule {

    private static final int LIMIT = 20;

    @Override
    public String key() {
        return "broken-images";
    }

    @Override
    public List<AuditFinding> evaluate(PageScanResult scan) {
        return scan.images().stream()
                .filter(image -> !image.src().isBlank())
                .filter(image -> !image.complete() || image.naturalWidth() == 0)
                .filter(image -> !image.lazy())
                .limit(LIMIT)
                .map(image -> new AuditFinding(
                        key(), AuditSeverity.ERROR, AuditCategory.IMAGES,
                        "Битое изображение",
                        "Изображение '" + image.src() + "' не загрузилось или имеет нулевые размеры",
                        "Все изображения страницы загружены и имеют ненулевые размеры",
                        List.of(image.src()),
                        0))
                .toList();
    }
}