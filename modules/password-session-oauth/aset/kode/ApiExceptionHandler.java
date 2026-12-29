package lab.idp.akun.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(BelumDikerjakanException.class)
    ProblemDetail belum(BelumDikerjakanException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_IMPLEMENTED, "Belum dikerjakan, " + e.getMessage());
    }

    @ExceptionHandler(KonflikException.class)
    ProblemDetail konflik(KonflikException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(TidakBerhakException.class)
    ProblemDetail tidakBerhak(TidakBerhakException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    // Nilai yang ditolak sengaja tidak ikut dikirim, karena bisa berupa password.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail tidakValid(MethodArgumentNotValidException e) {
        String field = String.join(", ", e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField()).distinct().sorted().toList());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Input tidak sah: " + field);
    }
}
