package com.healthtracker.osgi.core.impl;

import com.healthtracker.osgi.core.api.AuditAction;
import com.healthtracker.osgi.core.api.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

// The core services without Felix: log in, password reset, roles, coaches, suspend and audit log
class CoreServicesTest {
    private LocalDateTime clock = LocalDateTime.now();
    private String lastEmail;
    private AuthServiceImpl auth;
    private UserServiceImpl users;
    private AuditServiceImpl audit;
    private User ali;
    private User siti;

    @BeforeEach
    void setUp() {
        UserStore store = new UserStore();
        PasswordHasher hasher = new PasswordHasher();
        audit = new AuditServiceImpl();
        EmailSender emails = new EmailSender() {
            @Override
            public void send(String to, String subject, String body) {
                lastEmail = body;
            }
        };
        auth = new AuthServiceImpl(store, hasher, audit, emails) {
            @Override
            LocalDateTime now() {
                return clock;
            }
        };
        audit.setAuth(auth);
        users = new UserServiceImpl(store, hasher, auth, audit);
        users.createDefaultAdmin();
        ali = users.register("Ali", "Tan", "ali@test.com", "pass123", "pass123");
        siti = users.register("Siti", "Lim", "siti@test.com", "pass123", "pass123");
    }

    private void loginAdmin() {
        auth.adminLogin("admin@admin.com", "admin", "admin");
    }

    private String requestCode() {
        auth.requestPasswordReset("ali@test.com");
        return lastEmail.replaceAll(".*code is (\\d{6}).*", "$1");
    }

    @Test
    void registerChecksItsInput() {
        assertThrows(IllegalArgumentException.class, () -> users.register("A", "B", "ali@test.com", "pass123", "pass123"));
        assertThrows(IllegalArgumentException.class, () -> users.register("A", "B", "new@test.com", "pass123", "other12"));
        assertThrows(IllegalArgumentException.class, () -> users.register("A", "B", "new@test.com", "12345", "12345"));
    }

    @Test
    void capitalLettersAndSpacesInTheEmailDoNotMatter() {
        assertThrows(IllegalArgumentException.class, () -> users.register("A", "B", "ALI@Test.com", "pass123", "pass123"));
        assertThrows(IllegalArgumentException.class, () -> users.register("A", "B", " ali@test.com ", "pass123", "pass123"));
        assertEquals(ali.getId(), auth.login("ALI@Test.com", "pass123").getId());
    }

    @Test
    void aSuspendedUserIsLoggedOutAndCannotLogIn() {
        loginAdmin();
        users.suspend(ali.getId());
        var error = assertThrows(SecurityException.class, () -> auth.login("ali@test.com", "pass123"));
        assertEquals("Your account is suspended. Please contact an admin.", error.getMessage());
        loginAdmin();
        users.reactivate(ali.getId());
        auth.login("ali@test.com", "pass123");
        ali.setStatus("suspended"); // suspended by someone else while logged in
        assertTrue(auth.currentUser().isEmpty());
    }

    @Test
    void anAdminAccountCannotBeChanged() {
        loginAdmin();
        long admin = auth.requireLogin().getId();
        assertThrows(IllegalArgumentException.class, () -> users.suspend(admin));
        assertThrows(IllegalArgumentException.class, () -> users.setRole(admin, "USER"));
    }

    // An admin cannot be reactivated, so this account would be locked forever
    @Test
    void aSuspendedUserCannotBecomeAnAdmin() {
        loginAdmin();
        users.suspend(ali.getId());
        assertThrows(IllegalArgumentException.class, () -> users.setRole(ali.getId(), "ADMIN"));
        users.reactivate(ali.getId());
        assertEquals("ADMIN", users.setRole(ali.getId(), "ADMIN").getRole());
    }

    // Other bundles keep data by user id while core-impl restarts with an empty store
    @Test
    void aRestartedStoreDoesNotReuseIds() {
        assertTrue(new UserStore().add(new User(), "hash").getId() > siti.getId());
    }

    @Test
    void onlyAdminCanManageUsers() {
        // The normal login does not ask for the admin code, so it refuses an admin
        var error = assertThrows(SecurityException.class, () -> auth.login("admin@admin.com", "admin"));
        assertEquals("Please use the admin login", error.getMessage());
        assertTrue(auth.currentUser().isEmpty());
        loginAdmin();
        assertEquals("Admin used the normal login", audit.search("admin@admin.com", AuditAction.LOGIN_FAILED).get(0).detail());
        auth.login("ali@test.com", "pass123");
        assertThrows(SecurityException.class, () -> users.setRole(ali.getId(), "ADMIN"));
        assertThrows(SecurityException.class, () -> users.suspend(siti.getId()));
        assertThrows(SecurityException.class, () -> audit.search("", null));
    }

    @Test
    void aCoachMayOnlyOpenAssignedMembersAndLosesThemWhenDemoted() {
        loginAdmin();
        assertThrows(IllegalArgumentException.class, () -> users.assignCoach(ali.getId(), siti.getId())); // not a coach
        users.setRole(siti.getId(), "coach");
        auth.login("siti@test.com", "pass123");
        assertThrows(SecurityException.class, () -> auth.requireAccessTo(ali.getId()));
        loginAdmin();
        users.assignCoach(ali.getId(), siti.getId());
        auth.login("siti@test.com", "pass123");
        assertEquals(ali, auth.requireAccessTo(ali.getId()));
        loginAdmin();
        users.setRole(siti.getId(), "USER");
        assertNull(ali.getCoachId());
        auth.login("siti@test.com", "pass123");
        assertThrows(SecurityException.class, () -> auth.requireAccessTo(ali.getId()));
    }

    @Test
    void theResetCodeWorksOnce() {
        String code = requestCode();
        auth.resetPassword("ali@test.com", code, "newpass1", "newpass1");
        auth.login("ali@test.com", "newpass1");
        assertThrows(SecurityException.class, () -> auth.login("ali@test.com", "pass123"));
        assertThrows(IllegalArgumentException.class, () -> auth.resetPassword("ali@test.com", code, "again12", "again12"));
    }

    @Test
    void theResetCodeStopsAfterFiveWrongTriesOrTenMinutes() {
        String code = requestCode();
        String wrong = code.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            assertThrows(IllegalArgumentException.class, () -> auth.resetPassword("ali@test.com", wrong, "newpass1", "newpass1"));
        }
        assertThrows(IllegalArgumentException.class, () -> auth.resetPassword("ali@test.com", code, "newpass1", "newpass1"));

        // Asking again does not give 5 more guesses: no new code until the old one has expired
        lastEmail = null;
        auth.requestPasswordReset("ali@test.com");
        assertNull(lastEmail);

        clock = clock.plusMinutes(11);
        String second = requestCode();
        clock = clock.plusMinutes(11);
        assertThrows(IllegalArgumentException.class, () -> auth.resetPassword("ali@test.com", second, "newpass1", "newpass1"));
    }

    @Test
    void aNewCodeKeepsTheWrongTries() {
        String code = requestCode();
        String wrong = code.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 4; i++) {
            assertThrows(IllegalArgumentException.class, () -> auth.resetPassword("ali@test.com", wrong, "newpass1", "newpass1"));
        }
        String second = requestCode();
        String wrong2 = second.equals("000000") ? "000001" : "000000";
        assertThrows(IllegalArgumentException.class, () -> auth.resetPassword("ali@test.com", wrong2, "newpass1", "newpass1"));
        assertThrows(IllegalArgumentException.class, () -> auth.resetPassword("ali@test.com", second, "newpass1", "newpass1"));
    }

    @Test
    void anUnknownEmailGetsNoCode() {
        auth.requestPasswordReset("nobody@test.com");
        assertNull(lastEmail);
    }

    @Test
    void aLoginWithoutAnEmailDoesNotBreakTheAuditLog() {
        assertThrows(SecurityException.class, () -> auth.login(null, "x"));
        loginAdmin();
        assertEquals(1, audit.search("", AuditAction.LOGIN_FAILED).size());
        assertEquals(1, audit.search("siti", null).size());
    }

    @Test
    void theAuditLogFiltersByEmailAndAction() {
        assertThrows(SecurityException.class, () -> auth.login("ali@test.com", "wrong"));
        loginAdmin();
        users.suspend(ali.getId());
        assertEquals(3, audit.search("ali", null).size()); // registered, failed login, suspended
        assertEquals(AuditAction.ACCOUNT_SUSPENDED, audit.search("ali", null).get(0).action()); // newest first
        assertEquals(1, audit.search("ali", AuditAction.LOGIN_FAILED).size());
    }
}
