package com.koodnairobi.rentaltracker.domain;

import java.time.LocalDateTime;

/**
 * A person known to the system: the owner of the local account, or a renter
 * who was created the first time their name was used for a rental.
 */
public class User {

    private final int id;
    private final String username;
    private final String password;
    private final LocalDateTime createdAt;

    public User(int id, String username, String password, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return username;
    }
}
