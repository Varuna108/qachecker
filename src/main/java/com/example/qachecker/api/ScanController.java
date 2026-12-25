package com.example.qachecker.api;

import com.example.qachecker.scan.ScanOutcome;
import com.example.qachecker.scan.ScanService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Сканирование цели: снапшот + аудит + пересборка AUTO-чеклиста.
 * Пока синхронный (2–5 секунд); асинхронный контракт 202 + SSE придёт с runner'ом.
 */
@RestController
@RequestMapping("/api/targets")
public class ScanController {

    private final ScanService scanService;

    public ScanController(ScanService scanService) {
        this.scanService = scanService;
    }

    @PostMapping("/{targetId}/scan")
    public ScanOutcome scan(@PathVariable long targetId) {
        return scanService.scan(targetId);
    }
}