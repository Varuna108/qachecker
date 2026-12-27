package com.example.qachecker.api;

import com.example.qachecker.target.InvalidTargetException;
import com.example.qachecker.target.Target;
import com.example.qachecker.target.TargetService;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Цели: создание из URL (JSON) или загруженного .html (multipart), список, карточка.
 */
@RestController
@RequestMapping("/api/targets")
public class TargetController {

    private final TargetService service;

    public TargetController(TargetService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Target> createFromJson(@RequestBody CreateTargetRequest request) {
        Target target = service.createFromUrl(request.url());
        return created(target);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Target> createFromUpload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidTargetException("загруженный файл пуст");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new InvalidTargetException("не удалось прочитать загруженный файл");
        }
        Target target = service.createFromHtml(file.getOriginalFilename(), content);
        return created(target);
    }

    @GetMapping
    public List<Target> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public Target get(@PathVariable long id) {
        return service.require(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<Target> created(Target target) {
        return ResponseEntity.created(URI.create("/api/targets/" + target.id())).body(target);
    }
}