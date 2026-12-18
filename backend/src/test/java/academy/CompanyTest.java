package academy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@EnabledIfEnvironmentVariable(named = "LAB_MYSQL", matches = "1")
@SpringBootTest
@AutoConfigureMockMvc
class CompanyTest {
    @Autowired MockMvc api;

    MockHttpSession select(String company, int id) throws Exception {
        return (MockHttpSession) api.perform(post("/api/session").contentType("application/json")
                .content("{\"id\":" + id + ",\"company\":\"" + company + "\"}"))
                .andExpect(status().isOk()).andReturn().getRequest().getSession();
    }

    @Test void identitiesAreScopedAndReusable() throws Exception {
        api.perform(get("/api/example")).andExpect(status().isUnauthorized());
        var first = select("acacia", 11);
        var second = select("bamboo", 11);
        var third = select("cedar", 41);
        for (var session : new MockHttpSession[]{first, second, third, first}) {
            String name = session == first ? "Acacia" : session == second ? "Bamboo" : "Cedar";
            api.perform(get("/api/example").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value(name+" · Room Booking"));
        }
        api.perform(post("/api/session").contentType("application/json")
            .content("{\"company\":\"scratch\",\"id\":31}")).andExpect(status().isBadRequest());
    }

    @Test void suppliedPathsAndStudentHooks() throws Exception {
        var admin=select("acacia",31);
        var employee=select("acacia",11);
        api.perform(get("/api/windows").session(admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items").isArray());
        api.perform(get("/api/rooms/11").session(admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(11));
        api.perform(get("/api/events").session(employee)).andExpect(status().isForbidden());
        api.perform(delete("/api/rooms/11").session(employee)).andExpect(status().isForbidden());
    }
}
