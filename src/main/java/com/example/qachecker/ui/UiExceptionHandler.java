package com.example.qachecker.ui;

import com.example.qachecker.checklist.ChecklistItemNotFoundException;
import com.example.qachecker.scan.ScanFailedException;
import com.example.qachecker.target.InvalidTargetException;
import com.example.qachecker.target.TargetNotFoundException;
import java.io.IOException;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Ошибки UI-слоя: вместо ProblemDetail — flash-сообщение и redirect обратно.
 * Ограничен хендлером {@link UiController} и стоит после
 * {@link com.example.qachecker.api.ApiExceptionHandler}, поэтому на
 * REST-хендлерах выигрывает ProblemDetail-версия.
 */
@ControllerAdvice(assignableTypes = UiController.class)
@Order(1)
public class UiExceptionHandler {

    @ExceptionHandler({TargetNotFoundException.class, ChecklistItemNotFoundException.class,
            InvalidTargetException.class, IllegalArgumentException.class})
    public String badRequest(RuntimeException exception, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", exception.getMessage());
        return "redirect:/";
    }

    @ExceptionHandler(IOException.class)
    public String ioError(IOException exception, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error",
                "ошибка ввода-вывода: " + exception.getMessage());
        return "redirect:/";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String uploadTooLarge(MaxUploadSizeExceededException exception,
            RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error",
                "загруженный файл слишком большой (лимит spring.servlet.multipart.max-file-size)");
        return "redirect:/";
    }

    @ExceptionHandler(ScanFailedException.class)
    public String scanFailed(ScanFailedException exception, RedirectAttributes redirectAttributes) {
        Throwable cause = exception.getCause();
        String detail = cause == null ? exception.getMessage() : describe(cause);
        redirectAttributes.addFlashAttribute("error",
                "Сканирование цели #" + exception.targetId() + " не удалось: " + detail);
        return "redirect:/targets/" + exception.targetId();
    }

    private static String describe(Throwable cause) {
        String text = cause.getMessage();
        return (cause.getClass().getSimpleName() + (text != null ? ": " + text : "")).trim();
    }
}