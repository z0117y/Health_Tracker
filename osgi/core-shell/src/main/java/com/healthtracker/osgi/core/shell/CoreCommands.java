package com.healthtracker.osgi.core.shell;

import com.healthtracker.osgi.core.api.AuditAction;
import com.healthtracker.osgi.core.api.AuditEntry;
import com.healthtracker.osgi.core.api.AuditService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.core.api.UserService;
import org.osgi.util.tracker.ServiceTracker;

import java.time.format.DateTimeFormatter;

// Gogo commands for login and users. Each public method is one command, e.g. "ht:login a@b.com pass".
public class CoreCommands {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    static final String[] FUNCTIONS = {"usage", "register", "login", "adminlogin", "logout", "whoami",
            "forgot", "resetpass", "users", "setrole", "assign", "unassign", "suspend", "reactivate", "audit"};

    private final ServiceTracker<AuthService, AuthService> authTracker;
    private final ServiceTracker<UserService, UserService> userTracker;
    private final ServiceTracker<AuditService, AuditService> auditTracker;

    CoreCommands(ServiceTracker<AuthService, AuthService> authTracker,
                 ServiceTracker<UserService, UserService> userTracker,
                 ServiceTracker<AuditService, AuditService> auditTracker) {
        this.authTracker = authTracker;
        this.userTracker = userTracker;
        this.auditTracker = auditTracker;
    }

    public String usage() {
        return String.join("\n",
            "Login and user commands",
            "  ht:register <first> <last> <email> <password> <confirm>   create a member account",
            "  ht:login <email> <password>                               log in",
            "  ht:adminlogin <email> <password> <adminCode>              admin log in",
            "  ht:logout                                                 log out",
            "  ht:whoami                                                 show the logged-in user",
            "  ht:forgot <email>                                         send a password reset code",
            "  ht:resetpass <email> <code> <newPassword> <confirm>       set a new password with the code",
            "  ht:users                                                  list users (ADMIN)",
            "  ht:setrole <userId> <USER|COACH|ADMIN>                    change a role (ADMIN)",
            "  ht:assign <memberId> <coachId>                            give a member a coach (ADMIN)",
            "  ht:unassign <memberId>                                    remove a member's coach (ADMIN)",
            "  ht:suspend <userId>                                       suspend an account (ADMIN)",
            "  ht:reactivate <userId>                                    reactivate an account (ADMIN)",
            "  ht:audit [email] [action]                                 show the audit log (ADMIN)",
            "Default admin: admin@admin.com / admin, admin code: admin");
    }

    public String register(String first, String last, String email, String password, String confirm) {
        return run(() -> {
            User u = userService().register(first, last, email, password, confirm);
            return "Registered user " + u.getId() + ": " + u.getEmail() + " (" + u.getRole() + ")";
        });
    }

    public String login(String email, String password) {
        return run(() -> "Welcome, " + describe(auth().login(email, password)));
    }

    public String adminlogin(String email, String password, String code) {
        return run(() -> "Welcome, " + describe(auth().adminLogin(email, password, code)));
    }

    public String logout() {
        return run(() -> {
            auth().logout();
            return "Logged out";
        });
    }

    public String whoami() {
        return run(() -> auth().currentUser().map(this::describe).orElse("Not logged in"));
    }

    public String users() {
        return run(() -> {
            StringBuilder out = new StringBuilder(String.format("%-4s %-28s %-22s %-7s %-10s %-6s%n",
                    "ID", "Email", "Name", "Role", "Status", "Coach"));
            for (User u : userService().getAllUsers()) {
                out.append(String.format("%-4d %-28s %-22s %-7s %-10s %-6s%n", u.getId(), u.getEmail(),
                        u.fullName(), u.getRole(), u.getStatus(), u.getCoachId() == null ? "-" : u.getCoachId()));
            }
            return out.toString();
        });
    }

    public String setrole(long id, String role) {
        return run(() -> "User " + id + " is now " + userService().setRole(id, role).getRole());
    }

    public String assign(long memberId, long coachId) {
        return run(() -> "User " + userService().assignCoach(memberId, coachId).getId() + " now has coach " + coachId);
    }

    public String unassign(long memberId) {
        return run(() -> "User " + userService().assignCoach(memberId, null).getId() + " has no coach now");
    }

    public String suspend(long id) {
        return run(() -> "User " + id + " is " + userService().suspend(id).getStatus());
    }

    public String reactivate(long id) {
        return run(() -> "User " + id + " is " + userService().reactivate(id).getStatus());
    }

    public String forgot(String email) {
        return run(() -> {
            auth().requestPasswordReset(email);
            return "If the email has an account, a code was sent. It works for 10 minutes.";
        });
    }

    public String resetpass(String email, String code, String newPassword, String confirm) {
        return run(() -> {
            auth().resetPassword(email, code, newPassword, confirm);
            return "Password changed. You can log in now.";
        });
    }

    public String audit() {
        return audit("", null);
    }

    public String audit(String email) {
        return audit(email, null);
    }

    public String audit(String email, String action) {
        return run(() -> {
            AuditAction filter = action == null ? null : AuditAction.valueOf(action.toUpperCase());
            StringBuilder out = new StringBuilder(String.format("%-9s %-25s %-20s %-20s %s%n",
                    "Time", "Action", "Account", "Done by", "Detail"));
            for (AuditEntry e : auditService().search(email, filter)) {
                out.append(String.format("%-9s %-25s %-20s %-20s %s%n", e.createdAt().format(TIME), e.action(),
                        e.userEmail(), e.actorEmail(), e.detail()));
            }
            return out.toString();
        });
    }

    private String describe(User u) {
        return u.fullName() + " (id " + u.getId() + ", " + u.getRole() + ")";
    }

    private AuthService auth() {
        AuthService s = authTracker.getService();
        if (s == null) {
            throw new IllegalStateException("AuthService is not available. Is core-impl started?");
        }
        return s;
    }

    private UserService userService() {
        UserService s = userTracker.getService();
        if (s == null) {
            throw new IllegalStateException("UserService is not available. Is core-impl started?");
        }
        return s;
    }

    private AuditService auditService() {
        AuditService s = auditTracker.getService();
        if (s == null) {
            throw new IllegalStateException("AuditService is not available. Is core-impl started?");
        }
        return s;
    }

    private interface Action {
        String call();
    }

    private String run(Action action) {
        try {
            return action.call();
        } catch (RuntimeException e) {
            return "Error: " + e.getMessage();
        }
    }
}
