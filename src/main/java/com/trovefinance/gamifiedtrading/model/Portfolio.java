package com.trovefinance.gamifiedtrading.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class Portfolio {
    private static final AtomicInteger ID_GEN = new AtomicInteger(1);
    private static final Logger logger = LoggerFactory.getLogger(Portfolio.class);

    private final String portfolioId;
    private final String userId;
    private final Map<String, Asset> assets = new ConcurrentHashMap<>();
    private double cashBalance; // initialised via constructor

    public Portfolio(String userId, double initialCash) {
        this.portfolioId = "portfolio-" + ID_GEN.getAndIncrement();
        this.userId = userId;
        this.cashBalance = initialCash;
    }

    public String getPortfolioId() { return portfolioId; }

    public String getUserId() {
        return userId;
    }

    public Map<String, Asset> getAssets() {
        return Collections.unmodifiableMap(assets);
    }

    public synchronized double getCashBalance() { return cashBalance; }

    public synchronized void depositCash(double amount) { this.cashBalance += amount; }

    public synchronized void withdrawCash(double amount) { this.cashBalance -= amount; }

    public synchronized void addOrUpdateAsset(String assetId, String name, double price, long quantity) {
        logger.debug("addOrUpdateAsset called: portfolio={}, asset={}, qty={}, price={}", portfolioId, assetId, quantity, price);
        Asset existing = assets.get(assetId);
        if (existing == null) {
            assets.put(assetId, new Asset(assetId, name, price, quantity));
        } else {
            // If quantity is zero, treat this as a price update only (market price refresh)
            if (quantity <= 0) {
                existing.setPrice(price);
            } else {
                // update average cost basis when adding quantity
                double prevQty = (double) existing.getQuantity();
                double prevCost = existing.getAverageCost();
                double addedCost = price * quantity;
                double newQty = prevQty + (double) quantity;
                double newAvg = (prevQty * prevCost + addedCost) / newQty;
                existing.setAverageCost(newAvg);
                existing.setPrice(price);
                existing.increaseQuantity(quantity);
            }
        }
    }

    public synchronized void removeAssetQuantity(String assetId, long quantity) {
        logger.debug("removeAssetQuantity: portfolio={}, asset={}, qty={}", portfolioId, assetId, quantity);
        Asset existing = assets.get(assetId);
        if (existing == null) return;
        existing.decreaseQuantity(quantity);
        if (existing.getQuantity() <= 0) {
            assets.remove(assetId);
        }
    }

    public synchronized double getPortfolioValue() {
        logger.trace("Calculating portfolioValue for {}", portfolioId);
        double v = cashBalance;
        for (Asset a : assets.values()) {
            v += a.getPrice() * a.getQuantity();
        }
        return v;
    }
}
