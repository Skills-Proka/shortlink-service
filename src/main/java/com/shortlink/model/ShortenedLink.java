package com.shortlink.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class ShortenedLink {
    private Long id;
    private Long userId;
    private String shortCode;
    private String originalUrl;
    private Integer maxClicks;
    private Integer currentClicks;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private Boolean isActive;

    public ShortenedLink(Long id, Long userId, String shortCode, String originalUrl,
                        Integer maxClicks, Integer currentClicks, LocalDateTime createdAt,
                        LocalDateTime expiresAt, Boolean isActive) {
        this.id = id;
        this.userId = userId;
        this.shortCode = shortCode;
        this.originalUrl = originalUrl;
        this.maxClicks = maxClicks;
        this.currentClicks = currentClicks;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.isActive = isActive;
    }

    public ShortenedLink(Long userId, String shortCode, String originalUrl,
                        Integer maxClicks, LocalDateTime expiresAt) {
        this.userId = userId;
        this.shortCode = shortCode;
        this.originalUrl = originalUrl;
        this.maxClicks = maxClicks;
        this.currentClicks = 0;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = expiresAt;
        this.isActive = true;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public String getOriginalUrl() {
        return originalUrl;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }

    public Integer getMaxClicks() {
        return maxClicks;
    }

    public void setMaxClicks(Integer maxClicks) {
        this.maxClicks = maxClicks;
    }

    public Integer getCurrentClicks() {
        return currentClicks;
    }

    public void setCurrentClicks(Integer currentClicks) {
        this.currentClicks = currentClicks;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean active) {
        isActive = active;
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean isClickLimitExceeded() {
        if (maxClicks == null) {
            return false; 
        }
        return currentClicks >= maxClicks;
    }

    public boolean isAvailable() {
        return isActive && !isExpired() && !isClickLimitExceeded();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ShortenedLink that = (ShortenedLink) o;
        return Objects.equals(id, that.id) &&
               Objects.equals(shortCode, that.shortCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, shortCode);
    }

    @Override
    public String toString() {
        return "ShortenedLink{" +
                "id=" + id +
                ", userId=" + userId +
                ", shortCode='" + shortCode + '\'' +
                ", originalUrl='" + originalUrl + '\'' +
                ", maxClicks=" + maxClicks +
                ", currentClicks=" + currentClicks +
                ", createdAt=" + createdAt +
                ", expiresAt=" + expiresAt +
                ", isActive=" + isActive +
                '}';
    }
}
