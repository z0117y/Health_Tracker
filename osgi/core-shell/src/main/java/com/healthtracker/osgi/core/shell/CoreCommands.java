package com.healthtracker.osgi.core.shell;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.core.api.UserService;
import org.osgi.util.tracker.ServiceTracker;

// Gogo commands for login and users. Each public method is one command, e.g. "ht:login a@b.com pass".
public class CoreCommands {

    static final String[] FUNCTIONS = {"usage", "register", "login", "adminlogin", "logout", "whoami",
            "users", "deluser", "setrole"};

    private final ServiceTracker<AuthService, AuthService> authTracker;
    private final ServiceTracker<UserService, UserService> userTracker;

    CoreCommands(ServiceTracker<AuthService, AuthService> authTracker,
                 ServiceTracker<UserService, UserService> userTracker) {
        this.authTracker = authTracker;
        this.userTracker = userTracker;
    }

    public String usage() {
        return String.join("\n",
            "Login and user commands",
            "  ht:register <first> <last> <email> <password> <confirm>   create a member account",
            "  ht:login <email> <password>                               log in",
            "  ht:adminlogin <email> <password> <adminCode>              admin log in",
            "  ht:logout                                                 log out",
            "  ht:whoami                                                 show the logged-in user",
            "  ht:users                                                  list users (ADMIN)",
            "  ht:setrole <userId> <USER|COACH|ADMIN>                    change a role (ADMIN)",
            "  ht:deluser <userId>                                       delete a user (ADMIN)",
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
            StringBuilder out = new StringBuilder(String.format("%-4s %-28s %-22s %-7s %-8s%n",
                    "ID", "Email", "Name", "Role", "Status"));
            for (User u : userService().getAllUsers()) {
                out.append(String.format("%-4d %-28s %-22s %-7s %-8s%n", u.getId(), u.getEmail(),
                        u.fullName(), u.getRole(), u.getStatus()));
            }
            return out.toString();
        });
    }

    public String setrole(long id, String role) {
        return run(() -> "User " + id + " is now " + userService().setRole(id, role).getRole());
    }

    public String deluser(long id) {
        return run(() -> {
            userService().deleteUser(id);
            return "Deleted user " + id;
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
