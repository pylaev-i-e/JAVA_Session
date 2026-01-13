package org.shortener;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ShortUrl {
    private final String shortCode;
    private String originalUrl;
    private final UUID userId;
    private int maxClicks;
    private final LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private int accessCount;

    public ShortUrl(String shortCode, String originalUrl, UUID userId, int maxClicks, int ttlMinutes) {
        this.shortCode = shortCode;
        this.originalUrl = originalUrl;
        this.userId = userId;
        this.maxClicks = maxClicks;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = createdAt.plusMinutes(ttlMinutes);
        this.accessCount = 0;
    }

    @JsonCreator
    public ShortUrl(@JsonProperty("shortCode") String shortCode,
                   @JsonProperty("originalUrl") String originalUrl,
                   @JsonProperty("userId") UUID userId,
                   @JsonProperty("maxClicks") int maxClicks, 
                   @JsonProperty("createdAt") LocalDateTime createdAt,
                   @JsonProperty("expiresAt") LocalDateTime expiresAt,
                   @JsonProperty("accessCount") int accessCount) {
        this.shortCode = shortCode;
        this.originalUrl = originalUrl;
        this.userId = userId;
        this.maxClicks = maxClicks;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.accessCount = accessCount;
    }

    public String getShortCode() {
        return shortCode;
    }

    public String getOriginalUrl() {
        return originalUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public UUID getUserId() {
        return userId;
    }

    public int getMaxClicks() {
        return maxClicks;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public int getAccessCount() {
        return accessCount;
    }

    public void incrementAccessCount() {
        accessCount++;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }

    public void setMaxClicks(int maxClicks) {
        if (maxClicks <= 0) {
            throw new IllegalArgumentException("Лимит переходов должен быть больше 0");
        }
        this.maxClicks = maxClicks;
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean isClickLimitExceeded() {
        return accessCount >= maxClicks;
    }

    public boolean isActive() {
        return !isExpired() && !isClickLimitExceeded();
    }

    public boolean canBeAccessed() {
        return !isExpired() && accessCount < maxClicks;
    }

    @Override
    public String toString() {
        return shortCode + " -> " + originalUrl + " (переходов: " + accessCount + "/" + maxClicks + 
               ", создан: " + createdAt + ", истекает: " + expiresAt + ", пользователь: " + userId + ")";
    }
}