package com.trovefinance.gamifiedtrading.service;

import com.trovefinance.gamifiedtrading.model.Asset;
import com.trovefinance.gamifiedtrading.model.Portfolio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class PortfolioAnalyticsService {
    private static final Logger logger = LoggerFactory.getLogger(PortfolioAnalyticsService.class);
    private final TradingService tradingService;

    public PortfolioAnalyticsService(TradingService tradingService) {
        this.tradingService = tradingService;
    }

    public PortfolioAnalytics getAnalytics(String userId) {
        logger.debug("getAnalytics called for user={}", userId);
        Portfolio p = tradingService.getPortfolios().get(userId);
        if (p == null) {
            logger.debug("getAnalytics: portfolio not found for user={}", userId);
            return null;
        }
        double cash = p.getCashBalance();
        double marketValue = 0.0;
        double costBasis = 0.0;
        Map<String, Double> allocation = new HashMap<>();
        for (Asset a : p.getAssets().values()) {
            double mv = a.getPrice() * a.getQuantity();
            double cb = a.getAverageCost() * a.getQuantity();
            marketValue += mv;
            costBasis += cb;
        }
        double unrealizedPnl = marketValue - costBasis;
        // allocation percentages (by market value)
        for (Asset a : p.getAssets().values()) {
            double mv = a.getPrice() * a.getQuantity();
            double pct = marketValue > 0 ? (mv / marketValue) * 100.0 : 0.0;
            allocation.put(a.getAssetId(), pct);
        }

        PortfolioAnalytics out = new PortfolioAnalytics();
        out.userId = userId;
        out.cashBalance = cash;
        out.marketValue = marketValue;
        out.costBasis = costBasis;
        out.unrealizedPnl = unrealizedPnl;
        out.allocation = allocation;
        logger.debug("getAnalytics: user={} marketValue={} costBasis={} unrealized={}", userId, marketValue, costBasis, unrealizedPnl);
        return out;
    }

    public static class PortfolioAnalytics {
        public String userId;
        public double cashBalance;
        public double marketValue;
        public double costBasis;
        public double unrealizedPnl;
        public Map<String, Double> allocation;
    }
}
