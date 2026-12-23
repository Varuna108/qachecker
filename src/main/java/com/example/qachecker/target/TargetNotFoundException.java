package com.example.qachecker.target;

/**
 * Цель не найдена по идентификатору.
 */
public class TargetNotFoundException extends RuntimeException {

    public TargetNotFoundException(long id) {
        super("target not found: id=" + id);
    }
}