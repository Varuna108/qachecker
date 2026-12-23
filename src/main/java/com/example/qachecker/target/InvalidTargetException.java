package com.example.qachecker.target;

/**
 * Некорректный источник цели (url или загруженный файл).
 */
public class InvalidTargetException extends RuntimeException {

    public InvalidTargetException(String message) {
        super(message);
    }
}