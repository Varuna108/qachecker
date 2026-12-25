package com.example.qachecker.scan;

/**
 * Скан завершился ошибкой (браузер/навигация/сбор данных).
 */
public class ScanFailedException extends RuntimeException {

    public ScanFailedException(long targetId, Throwable cause) {
        super("scan цели id=" + targetId + " завершился ошибкой", cause);
    }
}