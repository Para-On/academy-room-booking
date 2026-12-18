package academy;

import jakarta.servlet.http.*;
import java.lang.annotation.*;
import java.util.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

/** Supplied helper • JDBC rows use column names. Map them to the camelCase JSON the contract requires. */
final class Rows {
    private Rows() {}
    static String camel(String column) {
        var out = new StringBuilder();
        boolean upper = false;
        for (char c : column.toCharArray()) {
            if (c == '_') { upper = true; continue; }
            out.append(upper ? Character.toUpperCase(c) : c);
            upper = false;
        }
        return out.toString();
    }
    static Map<String,Object> camel(Map<String,Object> row) {
        Map<String,Object> out = new LinkedHashMap<>();
        row.forEach((k, v) -> out.put(camel(k), v));
        return out;
    }
    static List<Map<String,Object>> camel(List<Map<String,Object>> rows) {
        return rows.stream().map(Rows::camel).toList();
    }
}

/**
 * Supplied helper • The common list envelope {items, total, page, size}.
 * fromWhere and orderBy must be constants written by you; pass every user value in params.
 * Example: Paging.page(db, "e.*", "from employees e where e.active=1 and e.code like ?", "e.code, e.id",
 *                      List.of("%" + q + "%"), page, size)
 */
final class Paging {
    private Paging() {}
    static Map<String,Object> page(JdbcTemplate db, String columns, String fromWhere, String orderBy,
            List<?> params, int page, int size) {
        if (page < 0) throw Problem.field("page", "0 or more");
        if (size < 1 || size > 100) throw Problem.field("size", "1 to 100");
        Long total = db.queryForObject("select count(*) " + fromWhere, Long.class, params.toArray());
        List<Object> all = new ArrayList<>(params);
        all.add(size);
        all.add((long) page * size);
        var items = db.queryForList("select " + columns + " " + fromWhere + " order by " + orderBy
                + " limit ? offset ?", all.toArray());
        Map<String,Object> out = new LinkedHashMap<>();
        out.put("items", Rows.camel(items));
        out.put("total", total);
        out.put("page", page);
        out.put("size", size);
        return out;
    }
}

/**
 * Supplied helper • Declare the roles allowed on a handler. The check runs before the request body is read,
 * so a wrong role gets 403 even when the body is malformed. actor.require(...) inside a method also works.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Allow { String[] value(); }

@Configuration
class AllowCheck implements WebMvcConfigurer, HandlerInterceptor {
    @Override public void addInterceptors(InterceptorRegistry registry) { registry.addInterceptor(this); }
    @Override public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if (!(handler instanceof HandlerMethod method)) return true;
        Allow allow = method.getMethodAnnotation(Allow.class);
        if (allow == null) return true;
        var session = req.getSession(false);
        if (session == null || !(session.getAttribute("actor") instanceof Actor actor)
                || !Arrays.asList(allow.value()).contains(actor.role())) throw new Problem(403, "FORBIDDEN");
        return true;
    }
}

/**
 * Supplied test hook • Lets a test force a failure between two writes of one transaction, to prove rollback.
 * Production code calls Faults.check("name"); only tests call arm and disarm.
 */
final class Faults {
    private Faults() {}
    static final class Injected extends RuntimeException {
        Injected(String point) { super("INJECTED_FAILURE at " + point); }
    }
    private static volatile String armed = "";
    static void arm(String point) { armed = point; }
    static void disarm() { armed = ""; }
    static void check(String point) { if (point.equals(armed)) throw new Injected(point); }
}

/** Release image only • lets a browser reload a client-side route. Vite does this in development. */
@Controller
class Pages {
    @GetMapping({"/directory", "/setup", "/workflow"})
    String page() { return "forward:/index.html"; }
}
