package com.healthtracker.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthtracker.api.repository.UserRepository;
import com.healthtracker.api.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Shared helpers: the tests call the real REST API with real logins
@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @MockBean EmailService emails; // lets a test read the code that was "sent"

    ResultActions call(HttpMethod method, String url, String token, Object body) throws Exception {
        var request = request(method, url);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request);
    }

    ResultActions get(String url, String token) throws Exception {
        return call(HttpMethod.GET, url, token, null);
    }

    ResultActions put(String url, String token, Object body) throws Exception {
        return call(HttpMethod.PUT, url, token, body);
    }

    ResultActions post(String url, String token, Object body) throws Exception {
        return call(HttpMethod.POST, url, token, body);
    }

    JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    // Registers a new member with password "pass123" and returns the email
    String newUser(String name) throws Exception {
        String email = name + "-" + UUID.randomUUID() + "@test.com";
        register(email, "pass123", "pass123").andExpect(status().isOk());
        return email;
    }

    ResultActions register(String email, String password, String confirm) throws Exception {
        return post("/api/auth/register", null, Map.of("firstName", "Test", "lastName", "User",
                "email", email, "password", password, "confirmPassword", confirm));
    }

    ResultActions tryLogin(String email, String password) throws Exception {
        return post("/api/auth/login", null, Map.of("email", email, "password", password));
    }

    String login(String email) throws Exception {
        return read(tryLogin(email, "pass123").andExpect(status().isOk())).get("token").asText();
    }

    String adminToken() throws Exception {
        return read(post("/api/auth/admin/login", null, Map.of("email", "admin@admin.com", "password", "admin",
                "adminCode", "admin")).andExpect(status().isOk())).get("token").asText();
    }

    long id(String email) {
        return users.findByEmail(email).orElseThrow().getId();
    }

    String newCoach() throws Exception {
        String email = newUser("coach");
        put("/api/admin/users/" + id(email) + "/role", adminToken(), Map.of("role", "COACH")).andExpect(status().isOk());
        return email;
    }

    void assign(String member, String coach) throws Exception {
        put("/api/admin/users/" + id(member) + "/coach", adminToken(), Map.of("coachId", id(coach)))
                .andExpect(status().isOk());
    }
}
