package academy;

import java.net.*;
import java.net.http.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;

/**
 * Supplied test helper • Resets every company catalog to its fixture data without touching scratch or sandbox.
 * Call reset() at the start of each database test so tests do not depend on each other or on manual clicks.
 * Rows added by your own migrations' seed data are cleared too; put test data in your test instead.
 */
final class LabData {
    final JdbcTemplate db;
    LabData(JdbcTemplate db) { this.db = db; }

    void reset() {
        for (String company : Academy.COMPANIES) in(company, () -> db.execute((ConnectionCallback<Void>) con -> {
            try (var st = con.createStatement()) {
                st.execute("set foreign_key_checks=0");
                var tables = new ArrayList<String>();
                try (var rs = st.executeQuery("select table_name from information_schema.tables where table_schema=database()"
                        + " and table_type='BASE TABLE' and table_name<>'flyway_schema_history'")) {
                    while (rs.next()) tables.add(rs.getString(1));
                }
                for (String t : tables) st.execute("truncate table `" + t + "`");
                ScriptUtils.executeSqlScript(con, new ClassPathResource("db/fixtures/" + company + "/V2__demo_data.sql"));
                st.execute("set foreign_key_checks=1");
            }
            return null;
        }));
    }

    /** Runs database code against one company catalog, as the request filter does for the API. */
    <T> T in(String company, Supplier<T> work) {
        String previous = Academy.tenant.get();
        Academy.tenant.set(company);
        try { return work.get(); } finally {
            if (previous == null) Academy.tenant.remove(); else Academy.tenant.set(previous);
        }
    }
    void in(String company, Runnable work) { in(company, () -> { work.run(); return null; }); }

    int count(String company, String sql, Object... params) {
        return in(company, () -> db.queryForObject(sql, Integer.class, params));
    }
}

/** Supplied test helper • One browser-like client with its own session cookie, for two-client and role tests. */
final class LabClient {
    record Reply(int status, String body) {}
    private final String base;
    private final HttpClient http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
    LabClient(int port) { base = "http://127.0.0.1:" + port + "/api"; }

    LabClient as(String company, int actor) throws Exception {
        var r = post("/session", "{\"company\":\"" + company + "\",\"id\":" + actor + "}");
        if (r.status() != 200) throw new IllegalStateException("session " + r);
        return this;
    }
    Reply get(String path) throws Exception { return send(HttpRequest.newBuilder(URI.create(base + path)).GET()); }
    Reply post(String path, String json) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json == null ? "" : json)));
    }
    Reply put(String path, String json) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json)));
    }
    private Reply send(HttpRequest.Builder request) throws Exception {
        var r = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        return new Reply(r.statusCode(), r.body());
    }
}
