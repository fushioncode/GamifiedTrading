package com.trovefinance.gamifiedtrading.service;

import com.trovefinance.gamifiedtrading.model.Asset;
import com.trovefinance.gamifiedtrading.model.Portfolio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
@ConditionalOnProperty(prefix = "app.scheduler", name = "enabled", havingValue = "true", matchIfMissing = true)
public class PriceScheduler {
    private static final Logger logger = LoggerFactory.getLogger(PriceScheduler.class);
    private final TradingService tradingService;
    private final Random rnd = new Random();
    @Value("${app.price.maxChangePct:5.0}")
    private double maxChangePct = 5.0;

    public PriceScheduler(TradingService tradingService) {
        this.tradingService = tradingService;
    }

    // Run at configured rate to simulate market price changes
    @Scheduled(fixedRateString = "${app.scheduler.fixedRateMillis:10000}")
    public void tick() {
        try {
            logger.debug("PriceScheduler tick - updating random asset prices");
            double maxPct = this.maxChangePct;
            for (Portfolio p : tradingService.getPortfolios().values()) {
                for (Asset a : p.getAssets().values()) {
                    double changePct = (rnd.nextDouble() * (maxPct * 2.0)) - maxPct; // -max..+max
                    double newPrice = a.getPrice() * (1.0 + (changePct / 100.0));
                    // update price only (quantity = 0)
                    p.addOrUpdateAsset(a.getAssetId(), a.getName(), newPrice, 0);
                    logger.debug("Updated price for {} to {} (change {}%)", a.getAssetId(), newPrice, changePct);
                }
            }
        } catch (Exception ex) {
            logger.error("PriceScheduler tick failed", ex);
        }
    }
}
