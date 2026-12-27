package com.example.qachecker.ui;

import com.example.qachecker.checklist.ChecklistItemNotFoundException;
import com.example.qachecker.scan.ScanFailedException;
import com.example.qachecker.target.InvalidTargetException;
import com.example.qachecker.target.TargetNotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Ошибки UI-слоя: вместо ProblemDetail — flash-сообщение и redirect обратно.
 * Стоит после {@link com.example.qachecker.api.ApiExceptionHandler}, поэтому на
 * REST-хендлерах выигрывает ProblemDetail-версия.
 */
@ControllerAdvice
@Order(1)
public class UiExceptionHandler {

    @ExceptionHandler({TargetNotFoundException.class, ChecklistItemNotFoundException.class,
            InvalidTargetException.class})
    public String notFound(RuntimeException exception, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", exception.getMessage());
        return "redirect:/";
    }

    @ExceptionHandler(ScanFailedException.class)
    public String scanFailed(ScanFailedException exception, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", "Сканирование цели #" + exception.targetId()
                + " не удалось: " + describe(exception.getCause()));
        return "redirect:/targets/" + exception.targetId();
    }

    private static String describe(Throwable cause) {
        String text = cause.getMessage();
        return (cause.getClass().getSimpleName() + (text != null ? ": " + text : "")).trim();
    }
}