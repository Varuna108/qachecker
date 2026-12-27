package com.example.qachecker.ui;

import com.example.qachecker.audit.AuditFindingRepository;
import com.example.qachecker.checklist.ChecklistService;
import com.example.qachecker.scan.ScanService;
import com.example.qachecker.scan.Snapshot;
import com.example.qachecker.scan.SnapshotRepository;
import com.example.qachecker.target.TargetService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

/**
 * Серверный UI: список целей, карточка цели с чек-листом, формы действий.
 * Формы постят на /ui/* и делают redirect обратно; REST для машин — в пакете api.
 */
@Controller
public class UiController {

    private final TargetService targetService;
    private final ChecklistService checklistService;
    private final ScanService scanService;
    private final SnapshotRepository snapshotRepository;
    private final AuditFindingRepository auditFindingRepository;
    private final ObjectMapper objectMapper;

    public UiController(TargetService targetService,
            ChecklistService checklistService,
            ScanService scanService,
            SnapshotRepository snapshotRepository,
            AuditFindingRepository auditFindingRepository,
            ObjectMapper objectMapper) {
        this.targetService = targetService;
        this.checklistService = checklistService;
        this.scanService = scanService;
        this.snapshotRepository = snapshotRepository;
        this.auditFindingRepository = auditFindingRepository;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("targets", targetService.list());
        return "index";
    }

    @PostMapping("/ui/targets")
    public String createFromUrl(@RequestParam String url) {
        targetService.createFromUrl(url);
        return "redirect:/";
    }

    @PostMapping("/ui/targets/upload")
    public String upload(@RequestParam("file") MultipartFile file) throws IOException {
        targetService.createFromHtml(file.getOriginalFilename(), file.getBytes());
        return "redirect:/";
    }

    @PostMapping("/ui/targets/{id}/scan")
    public String scan(@PathVariable long id) {
        scanService.scan(id);
        return "redirect:/targets/" + id;
    }

    @PostMapping("/ui/targets/{id}/delete")
    public String deleteTarget(@PathVariable long id) {
        targetService.delete(id);
        return "redirect:/";
    }

    @GetMapping("/targets/{id}")
    public String target(@PathVariable long id, Model model) {
        model.addAttribute("target", targetService.require(id));
        model.addAttribute("checklist", checklistService.list(id));
        Snapshot snapshot = snapshotRepository.findLatest(id).orElse(null);
        model.addAttribute("snapshot", snapshot);
        if (snapshot != null) {
            model.addAttribute("findings", auditFindingRepository.findBySnapshot(snapshot.id()));
            model.addAttribute("ariaTree", prettyAria(snapshot.ariaTreeJson()));
        }
        return "target";
    }

    @PostMapping("/ui/targets/{targetId}/checklist")
    public String addItem(@PathVariable long targetId,
            @RequestParam String title,
            @RequestParam(required = false) String expectedResult) {
        checklistService.addUserItem(targetId, title, expectedResult, null);
        return "redirect:/targets/" + targetId;
    }

    @PostMapping("/ui/checklist-items/{itemId}/delete")
    public String deleteItem(@PathVariable long itemId) {
        long targetId = checklistService.require(itemId).targetId();
        checklistService.remove(itemId);
        return "redirect:/targets/" + targetId;
    }

    /**
     * ARIA-дерево для просмотра в UI: pretty-print, при сбое — как есть.
     */
    private String prettyAria(String ariaTreeJson) {
        if (ariaTreeJson == null || ariaTreeJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(objectMapper.readTree(ariaTreeJson));
        } catch (JsonProcessingException e) {
            return ariaTreeJson;
        }
    }
}