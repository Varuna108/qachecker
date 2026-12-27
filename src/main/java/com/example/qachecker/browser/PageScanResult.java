package com.example.qachecker.browser;

import java.util.List;

/**
 * Результат одного сканирования страницы: всё, что удалось собрать
 * из консоли, сети, DOM и ARIA-дерева.
 */
public record PageScanResult(
        String url,
        String finalUrl,
        String title,
        long durationMs,
        List<ConsoleEntry> consoleEntries,
        List<NetworkEntry> networkEntries,
        List<ImageInfo> images,
        List<LinkInfo> links,
        List<FormInfo> forms,
        List<FieldInfo> inputs,
        String ariaTreeJson,
        String screenshotDesktop,
        String screenshotMobile) {

    public record ConsoleEntry(String kind, String text, String source) {
    }

    public record NetworkEntry(String url, String method, String resourceType, int status, String failure) {
    }

    public record ImageInfo(String src, int naturalWidth, int naturalHeight, boolean complete, boolean hasAlt,
            boolean lazy, boolean ariaHidden) {
    }

    public record LinkInfo(String href, String text, Integer status, String statusText) {
    }

    public record FormInfo(String name, String method, String action, List<FieldInfo> fields) {
    }

    public record FieldInfo(String tag, String type, String name, String id, boolean required, String label,
            String placeholder) {
    }
}