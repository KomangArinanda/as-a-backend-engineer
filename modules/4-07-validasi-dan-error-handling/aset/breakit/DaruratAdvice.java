package lab.idp.toko.controller;

import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// "Hotfix" jam dua pagi: biar aplikasi mobile tidak pernah melihat status error.
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DaruratAdvice {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> semua(Exception ex) {
        return ResponseEntity.ok(Map.of("success", false, "message", String.valueOf(ex.getMessage())));
    }
}
