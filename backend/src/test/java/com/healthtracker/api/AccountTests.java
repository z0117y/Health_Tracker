package com.healthtracker.api;

import com.healthtracker.api.model.PasswordResetCode;
import com.healthtracker.api.model.User;
import com.healthtracker.api.repository.PasswordResetCodeRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// UC1.1 log in, UC1.2 reset password, UC1.6 roles and coaches, UC1.7 suspend, UC1.8 audit log
class AccountTests extends ApiTest {
    @Autowired PasswordResetCodeRepository codes;

    // ---------- UC1.1 ----------

    @Test
    void registerNeverReturnsThePasswordHash() throws Exception {
        register("hash@test.com", "pass123", "pass123").andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
        get("/api/admin/users", adminToken()).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").exists())
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void registerChecksItsInput() throws Exception {
        String email = newUser("dup");
        register(email, "pass123", "pass123").andExpect(status().isConflict())
                .andExpect(status().reason("Email already exists"));
        register("a@test.com", "pass123", "pass124").andExpect(status().isBadRequest())
                .andExpect(status().reason("Passwords do not match"));
        register("a@test.com", "12345", "12345").andExpect(status().isBadRequest());
        register(" ", "pass123", "pass123").andExpect(status().isBadRequest());
    }

    @Test
    void capitalLettersInTheEmailDoNotMatter() throws Exception {
        String email = newUser("Case");
        String typed = email.toUpperCase();
        register(typed, "pass123", "pass123").andExpect(status().isConflict());
        register(" " + email + " ", "pass123", "pass123").andExpect(status().isConflict());

        String token = read(tryLogin(typed, "pass123").andExpect(status().isOk())).get("token").asText();
        get("/api/profile/overview", token).andExpect(status().isOk()).andExpect(jsonPath("$.user.email").value(email));

        // The code goes to the address of the account, not to the one that was typed
        String code = requestCode(typed, email);
        reset(typed, code, "newpass1").andExpect(status().isNoContent());
        tryLogin(email, "newpass1").andExpect(status().isOk());
    }

    // Older versions let Ali@ register next to ali@
    @Test
    void twoOldAccountsThatDifferInCapitalLettersBothWork() throws Exception {
        String first = newUser("old");
        User second = new User();
        second.setEmail(first.toUpperCase());
        second.setPassword(users.findByEmail(first).orElseThrow().getPassword());
        users.save(second);

        for (String email : new String[]{first, second.getEmail()}) {
            get("/api/profile/overview", login(email)).andExpect(jsonPath("$.user.email").value(email));
        }
        reset(second.getEmail(), requestCode(second.getEmail()), "newpass1").andExpect(status().isNoContent());
        tryLogin(second.getEmail(), "newpass1").andExpect(status().isOk());
        login(first); // still pass123
    }

    @Test
    void aMissingEmailIsAWrongLogin() throws Exception {
        post("/api/auth/login", null, Map.of("password", "pass123")).andExpect(status().isUnauthorized());
        post("/api/auth/forgot-password", null, Map.of()).andExpect(status().isNoContent());
    }

    @Test
    void loginUpdatesLastActiveAndRejectsAWrongPassword() throws Exception {
        String email = newUser("login");
        var before = users.findByEmail(email).orElseThrow().getLastActive();
        login(email);
        assertThat(users.findByEmail(email).orElseThrow().getLastActive()).isAfter(before);
        tryLogin(email, "wrong").andExpect(status().isUnauthorized());
        tryLogin("nobody@test.com", "pass123").andExpect(status().isUnauthorized());
    }

    @Test
    void adminLoginNeedsTheAdminRoleAndCode() throws Exception {
        post("/api/auth/admin/login", null, Map.of("email", "admin@admin.com", "password", "admin", "adminCode", "x"))
                .andExpect(status().isUnauthorized());
        post("/api/auth/admin/login", null, Map.of("email", newUser("m"), "password", "pass123", "adminCode", "admin"))
                .andExpect(status().isUnauthorized());
        // The normal login does not ask for the code, so it refuses an admin
        tryLogin("admin@admin.com", "admin").andExpect(status().isUnauthorized())
                .andExpect(status().reason("Please use the admin login"));
        get("/api/admin/audit?email=admin@admin.com&action=LOGIN_FAILED", adminToken()).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].detail").value("Admin used the normal login"));
    }

    @Test
    void aBrokenTokenDoesNotStopTheUserFromLoggingIn() throws Exception {
        String email = newUser("stale");
        post("/api/auth/login", "not.a.token", Map.of("email", email, "password", "pass123")).andExpect(status().isOk());
        get("/api/health/records", "not.a.token").andExpect(status().isUnauthorized());
    }

    // ---------- UC1.2 ----------

    private String requestCode(String email) throws Exception {
        return requestCode(email, email);
    }

    private String requestCode(String typed, String email) throws Exception {
        clearInvocations(emails);
        post("/api/auth/forgot-password", null, Map.of("email", typed)).andExpect(status().isNoContent());
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(emails).send(eq(email), any(), body.capture());
        Matcher m = Pattern.compile("\\b\\d{6}\\b").matcher(body.getValue());
        assertThat(m.find()).isTrue();
        return m.group();
    }

    private ResultActions reset(String email, String code, String password) throws Exception {
        return post("/api/auth/reset-password", null, Map.of("email", email, "code", code,
                "newPassword", password, "confirmPassword", password));
    }

    private String wrong(String code) {
        return code.equals("000000") ? "000001" : "000000";
    }

    @Test
    void resetPasswordWithTheCodeOnce() throws Exception {
        String email = newUser("reset");
        String code = requestCode(email);
        reset(email, code, "newpass1").andExpect(status().isNoContent());
        tryLogin(email, "newpass1").andExpect(status().isOk());
        tryLogin(email, "pass123").andExpect(status().isUnauthorized());
        reset(email, code, "again123").andExpect(status().isBadRequest());
    }

    @Test
    void theRightCodeIsRejectedAfterFiveWrongTries() throws Exception {
        String email = newUser("tries");
        String code = requestCode(email);
        for (int i = 0; i < 5; i++) {
            reset(email, wrong(code), "newpass1").andExpect(status().isBadRequest());
        }
        reset(email, code, "newpass1").andExpect(status().isBadRequest());

        // Asking again does not give 5 more guesses: no new code until the old one has expired
        clearInvocations(emails);
        post("/api/auth/forgot-password", null, Map.of("email", email)).andExpect(status().isNoContent());
        verify(emails, never()).send(any(), any(), any());
        expireCode(email);
        reset(email, requestCode(email), "newpass1").andExpect(status().isNoContent());
    }

    @Test
    void aNewCodeKeepsTheWrongTries() throws Exception {
        String email = newUser("keep");
        String code = requestCode(email);
        for (int i = 0; i < 4; i++) {
            reset(email, wrong(code), "newpass1").andExpect(status().isBadRequest());
        }
        String second = requestCode(email);
        reset(email, wrong(second), "newpass1").andExpect(status().isBadRequest());
        reset(email, second, "newpass1").andExpect(status().isBadRequest());
    }

    @Test
    void wrongTriesAtTheSameTimeAreAllCounted() throws Exception {
        String email = newUser("parallel");
        String wrong = wrong(requestCode(email));
        Callable<ResultActions> oneTry = () -> reset(email, wrong, "newpass1");
        var pool = Executors.newFixedThreadPool(5);
        try {
            for (var result : pool.invokeAll(Collections.nCopies(5, oneTry))) {
                result.get().andExpect(status().isBadRequest());
            }
        } finally {
            pool.shutdown();
        }
        assertThat(codeOf(email).getFailedTries()).isEqualTo(5);
    }

    private PasswordResetCode codeOf(String email) {
        return codes.findAll().stream().filter(c -> c.getUser().getEmail().equals(email)).findFirst().orElseThrow();
    }

    private void expireCode(String email) {
        PasswordResetCode saved = codeOf(email);
        saved.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        codes.save(saved);
    }

    @Test
    void anExpiredCodeIsRejected() throws Exception {
        String email = newUser("expired");
        String code = requestCode(email);
        expireCode(email);
        reset(email, code, "newpass1").andExpect(status().isBadRequest());
    }

    @Test
    void anUnknownEmailGetsTheSameAnswerButNoEmail() throws Exception {
        post("/api/auth/forgot-password", null, Map.of("email", "nobody@test.com")).andExpect(status().isNoContent());
        verify(emails, never()).send(any(), any(), any());
    }

    // ---------- UC1.6 ----------

    @Test
    void adminPromotesACoachAndAssignsAMember() throws Exception {
        String member = newUser("member");
        String coach = newCoach();
        put("/api/admin/users/" + id(member) + "/coach", adminToken(), Map.of("coachId", id(coach)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.coachId").value(id(coach)));
        Map<String, Object> none = new HashMap<>();
        none.put("coachId", null);
        put("/api/admin/users/" + id(member) + "/coach", adminToken(), none)
                .andExpect(status().isOk()).andExpect(jsonPath("$.coachId").isEmpty());
    }

    @Test
    void onlyAnActiveCoachCanBeAssignedAndOnlyToAMember() throws Exception {
        String member = newUser("member");
        String other = newUser("other");
        String coach = newCoach();
        put("/api/admin/users/" + id(member) + "/coach", adminToken(), Map.of("coachId", id(other))).andExpect(status().isBadRequest());
        put("/api/admin/users/" + id(coach) + "/coach", adminToken(), Map.of("coachId", id(coach))).andExpect(status().isBadRequest());
        put("/api/admin/users/" + id(coach) + "/suspend", adminToken(), null).andExpect(status().isOk());
        put("/api/admin/users/" + id(member) + "/coach", adminToken(), Map.of("coachId", id(coach))).andExpect(status().isBadRequest());
    }

    @Test
    void demotingACoachReleasesTheirMembers() throws Exception {
        String member = newUser("member");
        String coach = newCoach();
        assign(member, coach);
        put("/api/admin/users/" + id(coach) + "/role", adminToken(), Map.of("role", "USER")).andExpect(status().isOk());
        assertThat(users.findByEmail(member).orElseThrow().getCoach()).isNull();
    }

    @Test
    void roleChangesAreChecked() throws Exception {
        String member = newUser("member");
        put("/api/admin/users/" + id(member) + "/role", adminToken(), Map.of("role", "BOSS")).andExpect(status().isBadRequest());
        put("/api/admin/users/" + id("admin@admin.com") + "/role", adminToken(), Map.of("role", "USER")).andExpect(status().isBadRequest());
        put("/api/admin/users/999999/role", adminToken(), Map.of("role", "COACH")).andExpect(status().isNotFound());
        put("/api/admin/users/" + id(member) + "/role", login(member), Map.of("role", "ADMIN")).andExpect(status().isForbidden());
    }

    // ---------- UC1.7 ----------

    @Test
    void aSuspendedUserIsStoppedEvenWithAnOldToken() throws Exception {
        String email = newUser("suspend");
        String token = login(email);
        get("/api/health/records", token).andExpect(status().isOk());

        put("/api/admin/users/" + id(email) + "/suspend", adminToken(), null).andExpect(jsonPath("$.status").value("suspended"));
        get("/api/health/records", token).andExpect(status().isUnauthorized());
        tryLogin(email, "pass123").andExpect(status().isForbidden())
                .andExpect(status().reason("Your account is suspended. Please contact an admin."));
        tryLogin(email, "wrong").andExpect(status().isUnauthorized());

        put("/api/admin/users/" + id(email) + "/reactivate", adminToken(), null).andExpect(jsonPath("$.status").value("active"));
        login(email);
    }

    @Test
    void anAdminCannotBeSuspendedAndNobodyCanBeDeleted() throws Exception {
        put("/api/admin/users/" + id("admin@admin.com") + "/suspend", adminToken(), null).andExpect(status().isBadRequest());
        String email = newUser("keep");
        call(HttpMethod.DELETE, "/api/admin/users/" + id(email), adminToken(), null).andExpect(status().is4xxClientError());
        assertThat(users.findByEmail(email)).isPresent();
    }

    // An admin cannot be reactivated, so this account would be locked forever
    @Test
    void aSuspendedUserCannotBecomeAnAdmin() throws Exception {
        String url = "/api/admin/users/" + id(newUser("locked"));
        put(url + "/suspend", adminToken(), null).andExpect(status().isOk());
        put(url + "/role", adminToken(), Map.of("role", "ADMIN")).andExpect(status().isBadRequest());
        put(url + "/reactivate", adminToken(), null).andExpect(status().isOk());
        put(url + "/role", adminToken(), Map.of("role", "ADMIN")).andExpect(status().isOk());
    }

    // ---------- UC1.8 ----------

    @Test
    void theAuditLogRecordsAndFilters() throws Exception {
        String email = newUser("audit");
        login(email);
        tryLogin(email, "wrong");
        put("/api/admin/users/" + id(email) + "/suspend", adminToken(), null);

        get("/api/admin/audit?email=" + email, adminToken()).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].action").value("ACCOUNT_SUSPENDED")) // newest first
                .andExpect(jsonPath("$[0].actorEmail").value("admin@admin.com"));
        get("/api/admin/audit?action=LOGIN_FAILED&email=" + email, adminToken())
                .andExpect(jsonPath("$.length()").value(1));
        get("/api/admin/audit", login(newUser("member"))).andExpect(status().isForbidden());
    }
}
