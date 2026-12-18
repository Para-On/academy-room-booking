package academy;

import java.util.*;
import org.flywaydb.core.Flyway;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import javax.sql.DataSource;

@SpringBootApplication
public class Academy {
    public static void main(String[] args) {
        SpringApplication.run(Academy.class, args);
    }

    static final List<String> COMPANIES = List.of("acacia", "bamboo", "cedar");
    static final ThreadLocal<String> tenant = new ThreadLocal<>();
    // The release kit runs the API in a container next to MySQL; local runs keep the defaults.
    static final String DB_HOST = System.getenv().getOrDefault("LAB_DB_HOST", "127.0.0.1") + ":"
            + System.getenv().getOrDefault("LAB_DB_PORT", "34063");

    @Bean
    DataSource trainingDatabase() {
        Map<Object,Object> sources = new LinkedHashMap<>();
        for (String name : COMPANIES) {
            String url = "jdbc:mysql://" + DB_HOST + "/" + name
                    + "?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"
                    + "&sslMode=DISABLED&allowPublicKeyRetrieval=true";
            DataSource db = new DriverManagerDataSource(url, "learner", "local-training-only");
            Flyway.configure().dataSource(db).cleanDisabled(true)
                    .locations("classpath:db/migration", "classpath:db/fixtures/" + name)
                    .load().migrate();
            sources.put(name, db);
        }
        var router = new AbstractRoutingDataSource() {
            @Override protected Object determineCurrentLookupKey() { return tenant.get(); }
        };
        // Hibernate needs the reference catalog for startup metadata.
        router.setDefaultTargetDataSource(sources.get("acacia"));
        router.setLenientFallback(false);
        router.setTargetDataSources(sources);
        return router;
    }
}
