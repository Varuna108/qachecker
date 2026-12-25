package com.example.qachecker.ui;

import com.example.qachecker.checklist.ChecklistService;
import com.example.qachecker.scan.ScanService;
import com.example.qachecker.target.TargetService;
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

    public UiController(TargetService targetService,
            ChecklistService checklistService,
            ScanService scanService) {
        this.targetService = targetService;
        this.checklistService = checklistService;
        this.scanService = scanService;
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

    @GetMapping("/targets/{id}")
    public String target(@PathVariable long id, Model model) {
        model.addAttribute("target", targetService.require(id));
        model.addAttribute("checklist", checklistService.list(id));
        return "target";
    }

    @PostMapping("/ui/targets/{targetId}/checklist")
    public String addItem(@PathVariable long targetId,
            @RequestParam String title,
            @RequestParam(required = false) String expectedResult) {
        checklistService.addUserItem(targetId, title, expectedResult, null);
        return "redirect:/targets/" + targetId;
    }

    @PostMapping("/ui/checklist-items/{itemId}/enabled")
    public String toggle(@PathVariable long itemId, @RequestParam boolean enabled) {
        long targetId = checklistService.require(itemId).targetId();
        checklistService.patch(itemId, enabled, null, null);
        return "redirect:/targets/" + targetId;
    }

    @PostMapping("/ui/checklist-items/{itemId}/delete")
    public String delete(@PathVariable long itemId) {
        long targetId = checklistService.require(itemId).targetId();
        checklistService.remove(itemId);
        return "redirect:/targets/" + targetId;
    }
}