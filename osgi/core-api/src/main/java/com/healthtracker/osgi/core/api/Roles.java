package com.healthtracker.osgi.core.api;

// Role names, the same strings as the Spring Boot app ("USER", "ADMIN") plus the group's "COACH".
public final class Roles {
    public static final String MEMBER = "USER";
    public static final String COACH = "COACH";
    public static final String ADMIN = "ADMIN";

    private Roles() {
    }

    public static boolean isValid(String role) {
        return MEMBER.equals(role) || COACH.equals(role) || ADMIN.equals(role);
    }
}
