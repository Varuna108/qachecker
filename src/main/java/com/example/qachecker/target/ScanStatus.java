package com.example.qachecker.target;

/**
 * Статус сканирования цели: NEW — принята, но не сканировалась,
 * SCANNED — снапшот и аудит выполнены, FAILED — скан завершился ошибкой.
 */
public enum ScanStatus {
    NEW, SCANNED, FAILED
}