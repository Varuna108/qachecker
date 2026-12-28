package com.example.qachecker.scan;

/**
 * Скан завершился ошибкой (браузер/навигация/сбор данных).
 */
public class ScanFailedException extends RuntimeException {

    private final long targetId;

    public ScanFailedException(long targetId, Throwable cause) {
        super("scan цели id=" + targetId + " завершился ошибкой", cause);
        this.targetId = targetId;
    }

    public long targetId() {
        return targetId;
    }
}