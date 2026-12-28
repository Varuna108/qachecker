package com.example.qachecker.api;

import com.example.qachecker.checklist.ChecklistItemNotFoundException;
import com.example.qachecker.scan.ScanFailedException;
import com.example.qachecker.target.InvalidTargetException;
import com.example.qachecker.target.TargetNotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.RestController;

/**
 * Единая обработка ошибок REST-слоя в ProblemDetail (RFC 9457).
 * Ограничена контроллерами @RestController и стоит перед UI-обработчиком
 * ({@link com.example.qachecker.ui.UiExceptionHandler}): на REST-хендлерах
 * выигрывает ProblemDetail, на UI — flash + redirect.
 */
@RestControllerAdvice(annotations = RestController.class)
@Order(0)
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