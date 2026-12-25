package com.healthtracker.api;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// UC1.3 biometrics, UC1.4 measurements, UC1.5 overview, and the coach rule used by Module 4
class ProfileTests extends ApiTest {

    private Map<String, Object> body(double height, double weight, LocalDate birth) {
        return new HashMap<>(Map.of("heightCm", height, "weightKg", weight, "birthDate", birth.toString(),
                "gender", "MALE", "activityLevel", "MODERATE"));
    }

    private LocalDate yearsAgo(int years) {
        return LocalDate.now().minusYears(years);
    }

    private ResultActions saveBiometrics(String token, double weight) throws Exception {
        return put("/api/profile/biometrics", token, body(175, weight, yearsAgo(25)));
    }

    private ResultActions measure(String token, int daysAgo, double weight) throws Exception {
        return post("/api/profile/measurements", token,
                Map.of("measuredOn", LocalDate.now().minusDays(daysAgo).toString(), "weightKg", weight));
    }

    // ---------- UC1.3 ----------

    @Test
    void savingBiometricsCalculatesBmiBmrAndTdee() throws Exception {
        String token = login(newUser("bio"));
        get("/api/profile/biometrics", token).andExpect(status().isOk()).andExpect(content().string(""));
        saveBiometrics(token, 70).andExpect(status().isOk())
                .andExpect(jsonPath("$.age").value(25))
                .andExpect(jsonPath("$.bmi").value(22.9)).andExpect(jsonPath("$.bmiCategory").value("NORMAL"))
                .andExpect(jsonPath("$.bmr").value(1674)).andExpect(jsonPath("$.tdee").value(2594));
        get("/api/profile/measurements", token).andExpect(jsonPath("$.measurements.length()").value(1));
    }

    @Test
    void biometricsOutsideTheLimitsAreRefused() throws Exception {
        String token = login(newUser("limits"));
        put("/api/profile/biometrics", token, body(99, 70, yearsAgo(25))).andExpect(status().isBadRequest())
                .andExpect(status().reason("Height must be between 100 and 250 cm"));
        put("/api/profile/biometrics", token, body(175, 301, yearsAgo(25))).andExpect(status().isBadRequest());
        put("/api/profile/biometrics", token, body(175, 70, yearsAgo(18).plusDays(1))).andExpect(status().isBadRequest());
        put("/api/profile/biometrics", token, body(175, 70, yearsAgo(18))).andExpect(status().isOk());
        Map<String, Object> noGender = body(175, 70, yearsAgo(25));
        noGender.remove("gender");
        put("/api/profile/biometrics", token, noGender).andExpect(status().isBadRequest());
    }

    // ---------- UC1.4 ----------

    @Test
    void theNewestDateIsTheCurrentWeight() throws Exception {
        String token = login(newUser("weight"));
        saveBiometrics(token, 70);
        measure(token, 10, 75).andExpect(status().isOk()); // added later, but for an older date
        get("/api/profile/biometrics", token).andExpect(jsonPath("$.weightKg").value(70.0));
        get("/api/profile/measurements", token)
                .andExpect(jsonPath("$.progress.changeSinceFirst").value(-5.0))
                .andExpect(jsonPath("$.progress.latestWeightKg").value(70.0));

        // Delete today's: the older one becomes the current weight again
        long today = read(get("/api/profile/measurements", token)).at("/measurements/1/id").asLong();
        call(HttpMethod.DELETE, "/api/profile/measurements/" + today, token, null).andExpect(status().isOk());
        get("/api/profile/biometrics", token).andExpect(jsonPath("$.weightKg").value(75.0));

        long last = read(get("/api/profile/measurements", token)).at("/measurements/0/id").asLong();
        call(HttpMethod.DELETE, "/api/profile/measurements/" + last, token, null).andExpect(status().isOk());
        get("/api/profile/biometrics", token).andExpect(status().isOk()).andExpect(jsonPath("$.bmi").isEmpty());
    }

    @Test
    void theSameDateIsUpdatedNotRepeated() throws Exception {
        String token = login(newUser("same"));
        measure(token, 0, 80);
        measure(token, 0, 79.5).andExpect(status().isOk());
        get("/api/profile/measurements", token).andExpect(jsonPath("$.measurements.length()").value(1))
                .andExpect(jsonPath("$.measurements[0].weightKg").value(79.5));
    }

    @Test
    void savingANewProfileWeightKeepsTodaysWaist() throws Exception {
        String token = login(newUser("waist"));
        post("/api/profile/measurements", token, Map.of("weightKg", 80, "waistCm", 85)).andExpect(status().isOk());
        saveBiometrics(token, 79);
        get("/api/profile/measurements", token).andExpect(jsonPath("$.measurements[0].weightKg").value(79.0))
                .andExpect(jsonPath("$.measurements[0].waistCm").value(85.0));
    }

    @Test
    void wrongMeasurementsAreRefused() throws Exception {
        String token = login(newUser("wrong"));
        measure(token, -1, 70).andExpect(status().isBadRequest()).andExpect(status().reason("The date cannot be in the future"));
        measure(token, 0, 0).andExpect(status().isBadRequest());
        post("/api/profile/measurements", token, Map.of("weightKg", 70, "bodyFatPct", 71)).andExpect(status().isBadRequest());
        post("/api/profile/measurements", token, Map.of("weightKg", 70, "waistCm", 39)).andExpect(status().isBadRequest());
    }

    @Test
    void aMemberCannotDeleteSomeoneElsesMeasurement() throws Exception {
        String owner = login(newUser("owner"));
        long id = read(measure(owner, 0, 70)).get("id").asLong();
        call(HttpMethod.DELETE, "/api/profile/measurements/" + id, login(newUser("thief")), null)
                .andExpect(status().isNotFound());
    }

    // ---------- UC1.5 ----------

    @Test
    void aCoachSeesOnlyAssignedMembersAndLosesThemWhenDemoted() throws Exception {
        String member = newUser("mine");
        String stranger = newUser("stranger");
        String coach = newCoach();
        assign(member, coach);
        saveBiometrics(login(member), 70);
        String token = login(coach);

        get("/api/profile/overview", token).andExpect(jsonPath("$.members.length()").value(1))
                .andExpect(jsonPath("$.members[0].user.email").value(member))
                .andExpect(jsonPath("$.members[0].biometrics.bmi").value(22.9));
        get("/api/profile/members/" + id(member), token).andExpect(status().isOk());
        get("/api/profile/members/" + id(stranger), token).andExpect(status().isForbidden());
        get("/api/nutrition/summary/" + id(member), token).andExpect(status().isOk());
        get("/api/nutrition/summary/" + id(stranger), token).andExpect(status().isForbidden())
                .andExpect(status().reason("This member is not assigned to you"));

        put("/api/admin/users/" + id(coach) + "/role", adminToken(), Map.of("role", "USER"));
        get("/api/profile/members/" + id(member), token).andExpect(status().isForbidden());
    }

    @Test
    void aMemberSeesTheirCoachButNotOtherMembers() throws Exception {
        String member = newUser("member");
        String coach = newCoach();
        assign(member, coach);
        String token = login(member);
        get("/api/profile/overview", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.user.coachName").value("Test User"))
                .andExpect(jsonPath("$.biometrics").isEmpty());
        get("/api/profile/members/" + id(newUser("other")), token).andExpect(status().isForbidden());
        get("/api/profile/biometrics", login(coach)).andExpect(status().isForbidden());
    }
}
