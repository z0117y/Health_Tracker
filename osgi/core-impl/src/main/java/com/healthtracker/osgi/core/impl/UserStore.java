package com.healthtracker.osgi.core.impl;

import com.healthtracker.osgi.core.api.User;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

// In-memory "users" table (the Spring Boot app uses PostgreSQL).
// Passwords are kept here, apart from the User objects other bundles receive.
public class UserStore {

    private final Map<Long, User> users = new ConcurrentHashMap<>();
    private final Map<Long, String> passwordHashes = new ConcurrentHashMap<>();
    // Static, so ids are not reused after core-impl stops and starts: other bundles keep their data by user id
    private static final AtomicLong nextId = new AtomicLong(1);

    public User add(User user, String passwordHash) {
        user.setId(nextId.getAndIncrement());
        users.put(user.getId(), user);
        passwordHashes.put(user.getId(), passwordHash);
        return user;
    }

    public Optional<User> findById(long id) {
        return Optional.ofNullable(users.get(id));
    }

    public Optional<User> findByEmail(String email) {
        return users.values().stream()
                .filter(u -> u.getEmail() != null && u.getEmail().equalsIgnoreCase(email))
                .findFirst();
    }

    public List<User> findAll() {
        List<User> list = new ArrayList<>(users.values());
        list.sort(Comparator.comparingLong(User::getId));
        return list;
    }

    public String passwordHashOf(long id) {
        return passwordHashes.get(id);
    }

    public void setPasswordHash(long id, String passwordHash) {
        passwordHashes.put(id, passwordHash);
    }
}
