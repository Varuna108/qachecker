package com.example.qachecker.checklist;

/**
 * Пункт чек-листа не найден по идентификатору.
 */
public class ChecklistItemNotFoundException extends RuntimeException {

    public ChecklistItemNotFoundException(long id) {
        super("checklist item не найден: id=" + id);
    }
}