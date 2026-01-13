package org.shortener;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

public class User {
    private final UUID userId;
    private final String username;
    private final String password;
    private final long createdAt;

    @JsonCreator
    public User(@JsonProperty("userId") UUID userId,
               @JsonProperty("username") String username,
               @JsonProperty("password") String password,
               @JsonProperty("createdAt") long createdAt) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.createdAt = createdAt;
    }

    public User(String username, String password) {
        this.userId = UUID.randomUUID();
        this.username = username;
        this.password = password;
        this.createdAt = System.currentTimeMillis();
    }

    public UUID getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public boolean checkPassword(String password) {
        return this.password.equals(password);
    }

    @Override
    public String toString() {
        return "User{username='" + username + "', userId=" + userId + ", createdAt=" + createdAt + "}";
    }
}
