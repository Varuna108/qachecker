package com.example.qachecker.scan;

import com.example.qachecker.artifacts.ArtifactStore;
import com.example.qachecker.audit.AuditEngine;
import com.example.qachecker.audit.AuditFinding;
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

/**
 * Оркестрация сканирования: цель → браузер → снапшот → аудит → AUTO-чеклист.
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
    private final AppProperties props;

    public ScanService(TargetService targetService,
            TargetRepository targetRepository,
            ArtifactStore artifactStore,
            PageScanner pageScanner,
            AuditEngine auditEngine,
            ChecklistService checklistService,
            SnapshotRepository snapshotRepository,
            AppProperties props) {
        this.targetService = targetService;
        this.targetRepository = targetRepository;
        this.artifactStore = artifactStore;
        this.pageScanner = pageScanner;
        this.auditEngine = auditEngine;
        this.checklistService = checklistService;
        this.snapshotRepository = snapshotRepository;
        this.props = props;
    }

    public ScanOutcome scan(long targetId) {
        Target target = targetService.require(targetId);
        String url = sourceUrl(target);
        Path screenshots = artifactStore.screenshotsDir(targetId);
        try {
            PageScanResult result = pageScanner.scan(url, screenshots);
            String desktop = relativizeOrNull(result.screenshotDesktop());
            String mobile = relativizeOrNull(result.screenshotMobile());
            long snapshotId = snapshotRepository.insert(targetId, result.ariaTreeJson(), viewport(), desktop);
            List<AuditFinding> findings = auditEngine.run(result);
            checklistService.regenerateAuto(targetId, findings);
            targetRepository.markScanned(targetId, result.title());
            return new ScanOutcome(targetId, snapshotId, result.title(), result.durationMs(),
                    desktop, mobile, findings);
        } catch (IOException e) {
            targetRepository.markFailed(targetId);
            throw new ScanFailedException(targetId, e);
        }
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

    private String viewport() {
        return props.getBrowser().getViewportWidth() + "x" + props.getBrowser().getViewportHeight();
    }

    private String relativizeOrNull(String absolutePath) {
        if (absolutePath == null || absolutePath.isBlank()) {
            return null;
        }
        return artifactStore.relativize(Path.of(absolutePath));
    }
}