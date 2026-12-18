package academy;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class RulesTest {
    @Test void fixtureSessionCannotInventARole() {
        var actor = new Actor("acacia", 11, "employee");
        Problem denied = assertThrows(Problem.class, () -> actor.require("admin"));
        assertEquals(403, denied.status);
    }

    @Disabled("T04: replace with true, false and boundary cases, then remove this annotation")
    @Test void businessRule() {
        fail("Write the first assertion before implementing Rules.check");
    }
}
