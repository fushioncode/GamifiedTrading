package com.trovefinance.gamifiedtrading.model;

import java.util.concurrent.atomic.AtomicInteger;

public class User {
    private static final AtomicInteger ID_GEN = new AtomicInteger(1);

    private final String userId;
    private String username;
    private int gemCount;
    private int rank;
    private int tradeCount;
    private int streakCount;

    public User(String username) {
        this.userId = "user-" + ID_GEN.getAndIncrement();
        this.username = username;
        this.gemCount = 0;
        this.rank = 0;
        this.tradeCount = 0;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public int getGemCount() {
        return gemCount;
    }

    public void addGems(int gems) {
        this.gemCount += gems;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public int getTradeCount() { return tradeCount; }

    public void incrementTradeCount() { this.tradeCount++; }

    public int getStreakCount() { return streakCount; }

    public void incrementStreak() { this.streakCount++; }

    public void resetStreak() { this.streakCount = 0; }

    @Override
    public String toString() {
        return "User{" + "userId='" + userId + '\'' + ", username='" + username + '\'' + ", gemCount=" + gemCount + ", rank=" + rank + '}';
    }
}
