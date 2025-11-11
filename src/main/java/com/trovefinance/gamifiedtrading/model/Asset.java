package com.trovefinance.gamifiedtrading.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Asset {
    private static final Logger logger = LoggerFactory.getLogger(Asset.class);
    private final String assetId;
    private final String name;
    private double price;
    private long quantity;
    private double averageCost;

    public Asset(String assetId, String name, double price, long quantity) {
        this.assetId = assetId;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.averageCost = price;
    }

    public String getAssetId() {
        return assetId;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public synchronized void setPrice(double price) {
        logger.trace("Asset.setPrice {}: {} -> {}", assetId, this.price, price);
        this.price = price;
    }

    public synchronized double getAverageCost() { return averageCost; }

    public synchronized void setAverageCost(double avg) { this.averageCost = avg; }

    public long getQuantity() {
        return quantity;
    }

    public synchronized void increaseQuantity(long q) { this.quantity += q; }

    public synchronized void decreaseQuantity(long q) { this.quantity -= q; }
}
