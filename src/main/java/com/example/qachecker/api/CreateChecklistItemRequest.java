package com.example.qachecker.api;

/**
 * Запрос создания пользовательского (USER) пункта чек-листа.
 */
public record CreateChecklistItemRequest(String title, String expectedResult, String category) {
}