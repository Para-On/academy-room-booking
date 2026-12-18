package academy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** Checks the supplied (not learner) routes against the contract. Runs in CI with LAB_MYSQL=1. */
@EnabledIfEnvironmentVariable(named = "LAB_MYSQL", matches = "1")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SuppliedPathsTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    LabData lab;
    Fixtures fx;

    @BeforeEach void reset() { lab = new LabData(db); fx = new Fixtures(lab); lab.reset(); }

    @Test void supplyDeclineNeedsAReasonAndRejectsRepeat() throws Exception {
        long id = fx.pendingBooking("acacia", 11, 11, "09:00", "10:00", 4);
        var coordinator = new LabClient(port).as("acacia", 21);
        var blank = coordinator.post("/bookings/" + id + "/decline", "{\"reason\":\" x \"}");
        assertEquals(400, blank.status());
        assertTrue(blank.body().contains("\"reason\""), blank.body());
        var ok = coordinator.post("/bookings/" + id + "/decline", "{\"reason\":\"Room needed\"}");
        assertEquals(200, ok.status());
        assertTrue(ok.body().contains("\"status\":\"DECLINED\"") && ok.body().contains("\"declineReason\":\"Room needed\""), ok.body());
        var again = coordinator.post("/bookings/" + id + "/decline", "{\"reason\":\"Room needed\"}");
        assertEquals(409, again.status());
        assertTrue(again.body().contains("ALREADY_DECIDED"), again.body());
        assertEquals(1, fx.events("acacia"));
    }

    @Test void roleIsCheckedBeforeTheBody() throws Exception {
        long id = fx.pendingBooking("acacia", 11, 11, "09:00", "10:00", 4);
        var employee = new LabClient(port).as("acacia", 11);
        assertEquals(403, employee.post("/bookings/" + id + "/decline", "{not json").status());
        assertEquals(403, employee.put("/rooms/11", "{not json").status());
        assertEquals("PENDING", fx.status("acacia", id));
    }

    @Test void editUsesTheContractEnvelope() throws Exception {
        var admin = new LabClient(port).as("acacia", 31);
        var tooLong = admin.put("/rooms/12", "{\"name\":\"" + "C".repeat(101) + "\",\"capacity\":3}");
        assertEquals(400, tooLong.status());
        assertTrue(tooLong.body().contains("\"name\""), tooLong.body());
        var zero = admin.put("/rooms/12", "{\"name\":\"Cove\",\"capacity\":0}");
        assertEquals(400, zero.status());
        assertTrue(zero.body().contains("\"capacity\""), zero.body());
        assertEquals(400, admin.put("/rooms/12", "{\"name\":\"Cove\",\"capacity\":1.5}").status());
        assertEquals(400, admin.put("/rooms/12", "{\"name\":\"Cove\",\"capacity\":3,\"code\":\"R099\"}").status());
        var renamed = admin.put("/rooms/12", "{\"name\":\" Cove Two \",\"capacity\":3}");
        assertEquals(200, renamed.status());
        assertTrue(renamed.body().contains("\"name\":\"Cove Two\"") && renamed.body().contains("\"siteId\":1"), renamed.body());

        fx.confirmedBooking("acacia", 11, 11, "16:00", "17:00", 6);
        assertEquals(409, admin.put("/rooms/11", "{\"name\":\"Bay\",\"capacity\":5}").status());
        assertEquals(6, fx.capacity("acacia", 11));
    }

    @Test void windowChangesKeepTimesValidAndUpcomingBookingsInside() throws Exception {
        var admin = new LabClient(port).as("acacia", 31);
        var offGrid = admin.put("/windows/1", "{\"opens\":\"10:07\",\"closes\":\"17:00\"}");
        assertEquals(400, offGrid.status());
        assertTrue(offGrid.body().contains("\"opens\""), offGrid.body());
        assertEquals(400, admin.put("/windows/1", "{\"opens\":\"17:00\",\"closes\":\"09:00\"}").status());
        assertEquals(400, admin.put("/windows/1", "{\"opens\":\"09:00\",\"closes\":\"17:00\",\"weekday\":2}").status());
        fx.confirmedBooking("acacia", 11, 11, "16:00", "17:00", 2);
        var tighter = admin.put("/windows/1", "{\"opens\":\"09:00\",\"closes\":\"16:00\"}");
        assertEquals(409, tighter.status());
        assertEquals("09:00:00-17:00:00", fx.window("acacia", 1));
        var wider = admin.put("/windows/1", "{\"opens\":\"08:00\",\"closes\":\"18:00\"}");
        assertEquals(200, wider.status());
        assertTrue(wider.body().contains("\"roomId\":11"), wider.body());
        assertEquals("08:00:00-18:00:00", fx.window("acacia", 1));
    }

    @Test void identicalPendingBookingMapsToDuplicatePending() {
        fx.pendingBooking("acacia", 11, 11, "09:00", "10:00", 4);
        fx.pendingBooking("acacia", 12, 11, "09:00", "10:00", 4);
        var e = assertThrows(DataIntegrityViolationException.class,
                () -> fx.pendingBooking("acacia", 11, 11, "09:00", "10:00", 2));
        var reply = new Errors().integrity(e);
        assertEquals(409, reply.getStatusCode().value());
        assertEquals("DUPLICATE_PENDING", ((java.util.Map<?,?>) reply.getBody()).get("code"));
    }

    @Test void listsLookupsAndMissingRoutes() throws Exception {
        var employee = new LabClient(port).as("acacia", 11);
        var page = employee.get("/windows?size=1&page=1");
        assertEquals(200, page.status());
        assertTrue(page.body().contains("\"total\":2") && page.body().contains("\"size\":1"), page.body());
        assertTrue(employee.get("/windows?roomId=12").body().contains("\"total\":1"));
        assertTrue(employee.get("/windows?q=cov").body().contains("\"total\":1"));
        assertEquals(400, employee.get("/windows?size=0").status());
        assertEquals(200, employee.get("/windows/1").status());
        assertTrue(employee.get("/sites").body().contains("North"));
        assertEquals(404, employee.get("/windows/199").status());
        assertEquals(404, employee.get("/rooms/199").status());
        assertTrue(employee.get("/nope").body().contains("\"code\":\"NOT_FOUND\""));
    }
}
