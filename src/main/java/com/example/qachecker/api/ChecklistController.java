package com.example.qachecker.api;

import com.example.qachecker.checklist.ChecklistItem;
import com.example.qachecker.checklist.ChecklistService;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Чек-лист: список и создание пунктов цели, точечные правки и удаление.
 */
@RestController
@RequestMapping("/api")
public class ChecklistController {

    private final ChecklistService service;

    public ChecklistController(ChecklistService service) {
        this.service = service;
    }

    @GetMapping("/targets/{targetId}/checklist")
    public List<ChecklistItem> list(@PathVariable long targetId) {
        return service.list(targetId);
    }

    @PostMapping("/targets/{targetId}/checklist")
    public ResponseEntity<ChecklistItem> add(@PathVariable long targetId,
            @RequestBody CreateChecklistItemRequest request) {
        ChecklistItem item = service.addUserItem(targetId, request.title(),
                request.expectedResult(), request.category());
        return ResponseEntity.created(URI.create("/api/checklist-items/" + item.id())).body(item);
    }

    @PatchMapping("/checklist-items/{itemId}")
    public ChecklistItem patch(@PathVariable long itemId,
            @RequestBody PatchChecklistItemRequest request) {
        return service.patch(itemId, request.enabled(), request.title(), request.expectedResult());
    }

    @DeleteMapping("/checklist-items/{itemId}")
    public ResponseEntity<Void> delete(@PathVariable long itemId) {
        service.remove(itemId);
        return ResponseEntity.noContent().build();
    }
}