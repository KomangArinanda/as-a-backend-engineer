package lab.idp.order.web;

import java.util.Map;
import lab.idp.order.service.StokHabisException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrorHandler {

    @ExceptionHandler(StokHabisException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> stok(StokHabisException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    Map<String, String> umum(Exception e) {
        return Map.of("error", e.getClass().getName(), "detail", String.valueOf(e.getMessage()));
    }
}
