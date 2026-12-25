package com.example.qachecker.api;

/**
 * Patch пункта чек-листа: null-поле означает «не менять».
 */
public record PatchChecklistItemRequest(Boolean enabled, String title, String expectedResult) {
}