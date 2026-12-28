package com.example.qachecker.scan;

import com.example.qachecker.artifacts.ArtifactStore;
import com.example.qachecker.audit.AuditEngine;
import com.example.qachecker.audit.AuditFinding;
import com.example.qachecker.audit.AuditFindingRepository;
import com.example.qachecker.browser.PageScanResult;
import com.example.qachecker.browser.PageScanner;
import com.example.qachecker.checklist.ChecklistService;
import com.example.qachecker.config.AppProperties;
import com.example.qachecker.target.SourceType;
import com.example.qachecker.target.Target;
import com.example.qachecker.target.TargetRepository;
import com.example.qachecker.target.TargetService;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Оркестрация сканирования: цель → браузер → снапшот → аудит → AUTO-чеклист.
 * <p>
 * Работа Playwright выполняется без открытой транзакции; все записи в БД
 * собраны в {@link #persistScan} и выполняются одной транзакцией
 * (TransactionTemplate). При любой ошибке цель помечается FAILED с текстом ошибки.
 */
@Service
public class ScanService {

    private final TargetService targetService;
    private final TargetRepository targetRepository;
    private final ArtifactStore artifactStore;
    private final PageScanner pageScanner;
    private final AuditEngine auditEngine;
    private final ChecklistService checklistService;
    private final SnapshotRepository snapshotRepository;
    private final AuditFindingRepository auditFindingRepository;
    private final AppProperties props;
    private final TransactionTemplate transactionTemplate;

    public ScanService(TargetService targetService,
            TargetRepository targetRepository,
            ArtifactStore artifactStore,
            PageScanner pageScanner,
            AuditEngine auditEngine,
            ChecklistService checklistService,
            SnapshotRepository snapshotRepository,
            AuditFindingRepository auditFindingRepository,
            AppProperties props,
            PlatformTransactionManager transactionManager) {
        this.targetService = targetService;
        this.targetRepository = targetRepository;
        this.artifactStore = artifactStore;
        this.pageScanner = pageScanner;
        this.auditEngine = auditEngine;
        this.checklistService = checklistService;
        this.snapshotRepository = snapshotRepository;
        this.auditFindingRepository = auditFindingRepository;
        this.props = props;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public ScanOutcome scan(long targetId) {
        Target target = targetService.require(targetId);
        String url = sourceUrl(target);
        Path screenshots = artifactStore.screenshotsDir(targetId);
        try {
            PageScanResult result = pageScanner.scan(url, screenshots);
            List<AuditFinding> findings = auditEngine.run(result);
            String desktop = relativizeOrNull(result.screenshotDesktop());
            String mobile = relativizeOrNull(result.screenshotMobile());
            long snapshotId = persistScan(targetId, result, desktop, mobile, findings);
            return new ScanOutcome(targetId, snapshotId, result.title(), result.durationMs(),
                    desktop, mobile, findings);
        } catch (RuntimeException | IOException e) {
            // markFailed должен срабатывать всегда — и на падении браузера, и на IO
            targetRepository.markFailed(targetId, describe(e));
            throw new ScanFailedException(targetId, e);
        }
    }

    /**
     * Все записи в БД одной транзакцией (Playwright уже отработал).
     */
    private long persistScan(long targetId, PageScanResult result, String desktopScreenshot,
            String mobileScreenshot, List<AuditFinding> findings) {
        Long snapshotId = transactionTemplate.execute(status -> {
            long id = snapshotRepository.insert(targetId, result, desktopViewport(), mobileViewport(),
                    desktopScreenshot, mobileScreenshot);
            auditFindingRepository.insertAll(id, findings);
            checklistService.regenerateAuto(targetId, findings);
            targetRepository.markScanned(targetId, result.title());
            return id;
        });
        return snapshotId == null ? 0L : snapshotId;
    }

    /**
     * URL для браузера: у HTML-цели — file:// URI артефакта.
     */
    private String sourceUrl(Target target) {
        if (target.sourceType() == SourceType.HTML) {
            return artifactStore.toFileUri(target.artifactPath());
        }
        return target.url();
    }

    private String desktopViewport() {
        return props.getBrowser().getViewportWidth() + "x" + props.getBrowser().getViewportHeight();
    }

    private String mobileViewport() {
        return props.getBrowser().getMobileViewportWidth() + "x" + props.getBrowser().getMobileViewportHeight();
    }

    private String relativizeOrNull(String absolutePath) {
        if (absolutePath == null || absolutePath.isBlank()) {
            return null;
        }
        return artifactStore.relativize(Path.of(absolutePath));
    }

    private static String describe(Throwable e) {
        String text = e.getMessage();
        return (e.getClass().getSimpleName() + (text != null ? ": " + text : "")).trim();
    }
}