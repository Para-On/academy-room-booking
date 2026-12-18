package academy;

import java.util.*;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** The common error envelope: code, message and fieldErrors keyed by camelCase field. */
class Problem extends RuntimeException {
    final int status;
    final Map<String,String> fieldErrors;
    Problem(int status, String code) { this(status, code, Map.of()); }
    Problem(int status, String code, Map<String,String> fieldErrors) {
        super(code); this.status = status; this.fieldErrors = fieldErrors;
    }
    static Problem exercise(String ticket) { return new Problem(501, "EXERCISE_" + ticket); }
    /** 400 INVALID_INPUT naming one field, e.g. Problem.field("fullName", "2 to 100 characters"). */
    static Problem field(String field, String reason) {
        return new Problem(400, "INVALID_INPUT", Map.of(field, reason));
    }
}

@RestControllerAdvice
class Errors {
    // MySQL: Duplicate entry 'x' for key 'employees.email'  -> DUPLICATE_EMAIL, field "email"
    private static final Pattern DUPLICATE = Pattern.compile("Duplicate entry .* for key '(?:[a-z_]+\\.)?([A-Za-z_]+)'");
    // MySQL: Data too long for column 'full_name'  -> 400 with field "fullName"
    private static final Pattern TOO_LONG = Pattern.compile("Data too long for column '([A-Za-z_]+)'");

    static ResponseEntity<Map<String,Object>> body(int status, String code, Map<String,String> fields) {
        return ResponseEntity.status(status).body(Map.of("code", code,
                "message", code.replace('_', ' '), "fieldErrors", fields));
    }

    @ExceptionHandler(Problem.class)
    ResponseEntity<?> problem(Problem p) { return body(p.status, p.getMessage(), p.fieldErrors); }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    ResponseEntity<?> malformed() { return body(400, "INVALID_INPUT", Map.of()); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> invalid(MethodArgumentNotValidException e) {
        Map<String,String> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return body(400, "INVALID_INPUT", fields);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> integrity(DataIntegrityViolationException e) {
        String detail = String.valueOf(e.getMostSpecificCause().getMessage());
        var duplicate = DUPLICATE.matcher(detail);
        if (duplicate.find()) {
            String key = duplicate.group(1);
            return body(409, "DUPLICATE_" + key.toUpperCase(Locale.ROOT), Map.of(Rows.camel(key), "already used"));
        }
        var tooLong = TOO_LONG.matcher(detail);
        if (tooLong.find()) return body(400, "INVALID_INPUT", Map.of(Rows.camel(tooLong.group(1)), "too long"));
        return body(409, "CONSTRAINT_CONFLICT", Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<?> missingRoute() { return body(404, "NOT_FOUND", Map.of()); }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<?> wrongMethod() { return body(405, "METHOD_NOT_ALLOWED", Map.of()); }

    @ExceptionHandler(Faults.Injected.class)
    ResponseEntity<?> injected() { return body(500, "INJECTED_FAILURE", Map.of()); }
}
