package com.example.qachecker.api;

import com.example.qachecker.checklist.ChecklistItemNotFoundException;
import com.example.qachecker.scan.ScanFailedException;
import com.example.qachecker.target.InvalidTargetException;
import com.example.qachecker.target.TargetNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Единая обработка ошибок REST-слоя в ProblemDetail (RFC 9457).
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({TargetNotFoundException.class, ChecklistItemNotFoundException.class})
    public ProblemDetail notFound(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({InvalidTargetException.class, IllegalArgumentException.class})
    public ProblemDetail badRequest(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(ScanFailedException.class)
    public ProblemDetail scanFailed(ScanFailedException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, exception.getMessage());
    }
}