package com.healthtracker.api;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HealthTests extends ApiTest {

    @Test
    void savingWithTheIdOfAnotherUsersRecordDoesNotChangeIt() throws Exception {
        String owner = login(newUser("owner"));
        long id = read(post("/api/health/records", owner, Map.of("steps", 5000)).andExpect(status().isOk())).get("id").asLong();

        String other = login(newUser("other"));
        post("/api/health/records", other, Map.of("id", id, "steps", 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$.steps").value(1));

        get("/api/health/records", owner).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].steps").value(5000));
    }
}
