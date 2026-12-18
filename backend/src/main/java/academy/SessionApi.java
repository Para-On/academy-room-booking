package academy;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;

record Actor(String company, int id, String role) {
    void require(String expected) {
        if (!role.equals(expected)) throw new Problem(403, "FORBIDDEN");
    }
}

@RestController
class SessionApi {
    // This intentionally open, local fixture selector is not real authentication.
    static final Map<Integer,String> ROLES = Map.of(11,"employee",12,"employee",
        21,"coordinator",31,"admin",41,"auditor");
    record Selection(String company, int id) {}

    @PostMapping("/api/session")
    Actor select(@RequestBody Selection choice, HttpServletRequest req) {
        if (choice.company() == null || !Academy.COMPANIES.contains(choice.company())
                || !ROLES.containsKey(choice.id())) throw new Problem(400,"INVALID_ACTOR");
        var actor = new Actor(choice.company(), choice.id(), ROLES.get(choice.id()));
        var old = req.getSession(false);
        if (old != null) old.invalidate();
        req.getSession().setAttribute("actor", actor);
        return actor;
    }

    @GetMapping("/api/session")
    Actor current(@SessionAttribute Actor actor) { return actor; }
}

@Component
class CompanyFilter extends OncePerRequestFilter {
    @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res,
            FilterChain chain) throws ServletException, IOException {
        boolean select = req.getMethod().equals("POST") && req.getRequestURI().equals("/api/session");
        if (select || !req.getRequestURI().startsWith("/api/")) {
            chain.doFilter(req, res);
            return;
        }
        var session = req.getSession(false);
        if (session == null || !(session.getAttribute("actor") instanceof Actor user)) {
            res.setStatus(401);
            res.setContentType("application/json");
            res.getWriter().write("{\"code\":\"SIGN_IN_REQUIRED\",\"message\":\"Select a training account\",\"fieldErrors\":{}}");
            return;
        }
        try {
            Academy.tenant.set(user.company());
            chain.doFilter(req,res);
        } finally { Academy.tenant.remove(); }
    }
}
