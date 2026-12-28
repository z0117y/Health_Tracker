package com.healthtracker.api;

import com.healthtracker.wellness.api.Wellness;
import com.healthtracker.wellness.api.Wellness.Goals;
import com.healthtracker.wellness.api.Wellness.Targets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class WellnessTests extends ApiTest {
    private static final String HEALTH = "/api/health";

    @Test
    void editingADateKeepsItsRecordAndRejectsBadMetrics() throws Exception {
        String token = login(newUser("wellness-edit"));
        String date = LocalDate.now().atStartOfDay().toString();
        long id = read(post(HEALTH + "/records", token, Map.of("date", date, "steps", 6000, "sleep", 7.5))
                .andExpect(status().isOk())).get("id").asLong();
        post(HEALTH + "/records", token, Map.of("date", date, "steps", 8000))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.sleep").value(7.5));
        post(HEALTH + "/records", token, Map.of("date", date, "sleep", 25))
                .andExpect(status().isBadRequest());
        get(HEALTH + "/records", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].steps").value(8000));
    }

    @Test
    void usesPersonalTargetsAndFindsAnomaliesAndStreaks() throws Exception {
        String token = login(newUser("wellness-goals"));
        LocalDate today = LocalDate.now();
        Targets daily = new Targets(5000, 400, 7, 1500);
        Targets weekly = new Targets(35000, 2800, 49, 10500);
        put(HEALTH + "/goals", token, new Goals(daily, weekly)).andExpect(status().isOk());
        for (int i = 2; i >= 0; i--) {
            post(HEALTH + "/records", token, Map.of("date", today.minusDays(i).atStartOfDay(), "steps", 6000,
                    "sleep", 5, "heartRate", i == 0 ? 105 : 70, "calories", 400, "water", 1800))
                    .andExpect(status().isOk());
        }
        get(HEALTH + "/summary?days=7", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.records.length()").value(3))
                .andExpect(jsonPath("$.daily[0].achieved").value(true))
                .andExpect(jsonPath("$.daily[2].achieved").value(false))
                .andExpect(jsonPath("$.dailyPercent").value(92.9))
                .andExpect(jsonPath("$.weekly[0].target").value(35000))
                .andExpect(jsonPath("$.alerts.length()").value(2))
                .andExpect(jsonPath("$.streaks.steps").value(3))
                .andExpect(jsonPath("$.streaks.sleep").value(0))
                .andExpect(jsonPath("$.streaks.water").value(3));

        String other = login(newUser("wellness-other"));
        get(HEALTH + "/goals", other).andExpect(jsonPath("$.daily.steps").value(10000));
        get(HEALTH + "/summary?days=30", other).andExpect(jsonPath("$.records").isEmpty());
        get(HEALTH + "/summary?days=15", token).andExpect(status().isBadRequest());
    }

    @Test
    void wearableImportIsAtomicDeduplicatedAndExportable() throws Exception {
        String token = login(newUser("wellness-sync"));
        LocalDate yesterday = LocalDate.now().minusDays(1);
        String row = yesterday + ",6000,400,75,7.5,1500\n";
        String csv = Wellness.CSV_HEADER + "\n" + row + row;
        upload(token, "watch.csv", csv).andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(1)).andExpect(jsonPath("$.skipped").value(1));
        upload(token, "watch.csv", csv).andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(0)).andExpect(jsonPath("$.skipped").value(2));
        String json = """
                [{"date":"%s","steps":4000,"calories":300,"heartRate":72,"sleep":8,"water":1200}]
                """.formatted(yesterday.minusDays(1));
        upload(token, "watch.json", json).andExpect(status().isOk()).andExpect(jsonPath("$.imported").value(1));
        String invalid = Wellness.CSV_HEADER + "\n" + yesterday.minusDays(2) + ",1234,400,70,8,1000\n"
                + yesterday.minusDays(3) + ",-1,400,70,8,1000\n";
        upload(token, "watch.csv", invalid).andExpect(status().isBadRequest());
        get(HEALTH + "/sync", token).andExpect(jsonPath("$.length()").value(3));
        get(HEALTH + "/records", token).andExpect(jsonPath("$.length()").value(2));
        get(HEALTH + "/report?format=csv&days=7", token).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(startsWith(Wellness.CSV_HEADER + "\r\n" + yesterday + ",6000")));
        get(HEALTH + "/report?format=pdf&days=30", token).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/pdf"))
                .andExpect(content().string(startsWith("%PDF-1.4")));
    }

    private ResultActions upload(String token, String filename, String data) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", filename, "application/octet-stream",
                data.getBytes(StandardCharsets.UTF_8));
        return mvc.perform(multipart(HEALTH + "/sync").file(file).header("Authorization", "Bearer " + token));
    }
}
