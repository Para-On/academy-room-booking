package academy;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

class Problem extends RuntimeException {
    final int status;
    Problem(int status, String code) { super(code); this.status = status; }
    static Problem exercise(String ticket) { return new Problem(501, "EXERCISE_" + ticket); }
}

@RestControllerAdvice
class Errors {
    @ExceptionHandler(Problem.class)
    ResponseEntity<?> problem(Problem p) {
        return ResponseEntity.status(p.status).body(Map.of("code",p.getMessage(),
                "message",p.getMessage().replace('_',' '),"fieldErrors",Map.of()));
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<?> malformed() { return problem(new Problem(400,"INVALID_INPUT")); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> duplicate() { return problem(new Problem(409,"CONSTRAINT_CONFLICT")); }
}
