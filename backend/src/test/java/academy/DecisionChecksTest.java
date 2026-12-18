package academy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Prepared race, rollback and role checks for POST /api/bookings/{id}/confirm.
 * They fail on the starter by design. Remove each @Disabled when its ticket says so, run them, and explain the result.
 */
@EnabledIfEnvironmentVariable(named = "LAB_MYSQL", matches = "1")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DecisionChecksTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    LabData lab;
    Fixtures fx;

    @BeforeEach void reset() { lab = new LabData(db); fx = new Fixtures(lab); lab.reset(); }
    @AfterEach void disarm() { Faults.disarm(); }

    @Disabled("T20: remove after your confirm action works")
    @Test void twoCoordinatorsConfirmOverlappingBookingsAndOnlyOneWins() throws Exception {
        long ana = fx.pendingBooking("acacia", 11, 11, "09:00", "10:00", 4);
        long ben = fx.pendingBooking("acacia", 12, 11, "09:30", "10:30", 4);
        long other = fx.pendingBooking("bamboo", 11, 11, "09:00", "10:00", 4);
        var first = new LabClient(port).as("acacia", 21);
        var second = new LabClient(port).as("acacia", 21);
        var replies = TwoClients.race(() -> first.post("/bookings/" + ana + "/confirm", null),
                () -> second.post("/bookings/" + ben + "/confirm", null));
        var codes = new TreeSet<Integer>();
        replies.forEach(r -> codes.add(r.status()));
        assertEquals(Set.of(200, 409), codes, replies.toString());
        assertTrue(replies.stream().anyMatch(r -> r.body().contains("BOOKING_CONFLICT")), replies.toString());
        assertEquals(Set.of("CONFIRMED", "PENDING"), Set.of(fx.status("acacia", ana), fx.status("acacia", ben)));
        assertEquals(1, lab.count("acacia", "select count(*) from events where action='CONFIRMED'"));
        assertEquals(1, fx.events("acacia"));
        assertEquals("PENDING", fx.status("bamboo", other));
        assertEquals(0, fx.events("bamboo"));
    }

    @Disabled("T20: remove after your confirm action works")
    @Test void adjacentBookingsBothConfirm() throws Exception {
        long nine = fx.pendingBooking("acacia", 11, 11, "09:00", "10:00", 4);
        long ten = fx.pendingBooking("acacia", 12, 11, "10:00", "11:00", 4);
        var first = new LabClient(port).as("acacia", 21);
        var second = new LabClient(port).as("acacia", 21);
        var replies = TwoClients.race(() -> first.post("/bookings/" + nine + "/confirm", null),
                () -> second.post("/bookings/" + ten + "/confirm", null));
        replies.forEach(r -> assertEquals(200, r.status(), replies.toString()));
        assertEquals("CONFIRMED", fx.status("acacia", nine));
        assertEquals("CONFIRMED", fx.status("acacia", ten));
        assertEquals(2, lab.count("acacia", "select count(*) from events where action='CONFIRMED'"));
    }

    @Disabled("T20: remove after your confirm action works")
    @Test void aFailureBeforeCommitChangesNothing() throws Exception {
        long id = fx.pendingBooking("acacia", 11, 11, "09:00", "10:00", 4);
        Faults.arm("decision");
        var reply = new LabClient(port).as("acacia", 21).post("/bookings/" + id + "/confirm", null);
        assertEquals(500, reply.status(), reply.body());
        assertEquals("PENDING", fx.status("acacia", id));
        assertEquals(0, fx.events("acacia"));
    }

    @Disabled("T23: remove after you add the server role check")
    @ParameterizedTest(name = "actor {0} cannot confirm")
    @ValueSource(ints = {11, 12, 31, 41})
    void onlyTheCoordinatorConfirms(int actor) throws Exception {
        long id = fx.pendingBooking("acacia", 11, 11, "09:00", "10:00", 4);
        assertEquals(403, new LabClient(port).as("acacia", actor).post("/bookings/" + id + "/confirm", null).status());
        assertEquals(401, new LabClient(port).post("/bookings/" + id + "/confirm", null).status());
        assertEquals("PENDING", fx.status("acacia", id));
        assertEquals(0, fx.events("acacia"));
    }
}
