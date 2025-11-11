package com.trovefinance.gamifiedtrading.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.trovefinance.gamifiedtrading.model.Portfolio;
import com.trovefinance.gamifiedtrading.model.User;
import com.trovefinance.gamifiedtrading.repository.PortfolioRepository;
import com.trovefinance.gamifiedtrading.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class TradingService {
    private static final Logger logger = LoggerFactory.getLogger(TradingService.class);
    private final UserRepository userRepository;
    private final PortfolioRepository portfolioRepository;
    private final LeaderboardService leaderboard;

    @Value("${app.portfolio.defaultCash:100000}")
    private double defaultCash = 100000.0;
    @Value("${app.portfolio.maxPerUser:1}")
    private int maxPortfoliosPerUser = 1;

    public TradingService(UserRepository userRepository, PortfolioRepository portfolioRepository, LeaderboardService leaderboard) {
        this.userRepository = userRepository;
        this.portfolioRepository = portfolioRepository;
        this.leaderboard = leaderboard;
    }

    // Create user
    public String createUser(String username) {
        logger.info("createUser: username={}", username);
        // Enforce unique usernames
        User existing = userRepository.findByUsername(username);
        if (existing != null) {
            logger.warn("createUser failed - duplicate username={}", username);
            throw new com.trovefinance.gamifiedtrading.exception.DuplicateException("username already exists");
        }
        User u = new User(username);
        userRepository.save(u);
        leaderboard.updateRanks();
        logger.info("user created: {} ({})", username, u.getUserId());
        return u.getUserId();
    }

    public String createPortfolio(String userId) {
        logger.info("createPortfolio called for userId={}", userId);
        // Verify user exists
        com.trovefinance.gamifiedtrading.model.User u = userRepository.findById(userId);
        if (u == null) {
            logger.warn("createPortfolio failed - user not found: {}", userId);
            throw new com.trovefinance.gamifiedtrading.exception.NotFoundException("User not found");
        }
        // Enforce maximum portfolios per user
        int current = portfolioRepository.countByUserId(userId);
        if (current >= maxPortfoliosPerUser) {
            logger.warn("createPortfolio failed - maximum reached for user {} (current={}, max={})", userId, current, maxPortfoliosPerUser);
            throw new com.trovefinance.gamifiedtrading.exception.DuplicateException("maximum portfolio reached");
        }
        com.trovefinance.gamifiedtrading.model.Portfolio p = new Portfolio(userId, defaultCash);
        portfolioRepository.save(p);
        logger.info("created portfolio {} for user {}", p.getPortfolioId(), userId);
        return p.getPortfolioId();
    }

    // Lookup portfolio by id
    public com.trovefinance.gamifiedtrading.model.Portfolio getPortfolioById(String portfolioId) {
        return portfolioRepository.findById(portfolioId);
    }

    public void addAssetToPortfolio(String userId, String assetId, String name, double price, long quantity) {
        logger.debug("addAssetToPortfolio user={}, asset={}, qty={}, price={}", userId, assetId, quantity, price);
        Portfolio p = portfolioRepository.findByUserId(userId);
        if (p == null) {
            logger.warn("addAssetToPortfolio failed - portfolio not found for user={}", userId);
            throw new com.trovefinance.gamifiedtrading.exception.NotFoundException("Portfolio not found");
        }
        p.addOrUpdateAsset(assetId, name, price, quantity);
    }

    public void buyAsset(String userId, String assetId, String name, double price, long quantity) {
        logger.debug("buyAsset user={}, asset={}, qty={}, price={}", userId, assetId, quantity, price);
        Portfolio p = portfolioRepository.findByUserId(userId);
        User u = userRepository.findById(userId);
        if (u == null) {
            logger.warn("buyAsset failed - user not found: {}", userId);
            throw new com.trovefinance.gamifiedtrading.exception.NotFoundException("User not found");
        }
        if (p == null) {
            logger.warn("buyAsset failed - portfolio not found for user={}", userId);
            throw new com.trovefinance.gamifiedtrading.exception.NotFoundException("Portfolio not found");
        }
        double cost = price * quantity;
        if (p.getCashBalance() < cost) {
            logger.warn("buyAsset failed - insufficient funds user={} need={} have={}", userId, cost, p.getCashBalance());
            throw new com.trovefinance.gamifiedtrading.exception.InsufficientFundsException("Insufficient funds to buy asset");
        }
        p.withdrawCash(cost);
        p.addOrUpdateAsset(assetId, name, price, quantity);
        onTradeCompleted(u);
    }

    public void sellAsset(String userId, String assetId, long quantity) {
        logger.debug("sellAsset user={}, asset={}, qty={}", userId, assetId, quantity);
        Portfolio p = portfolioRepository.findByUserId(userId);
        User u = userRepository.findById(userId);
        if (u == null) {
            logger.warn("sellAsset failed - user not found: {}", userId);
            throw new com.trovefinance.gamifiedtrading.exception.NotFoundException("User not found");
        }
        if (p == null) {
            logger.warn("sellAsset failed - portfolio not found for user={}", userId);
            throw new com.trovefinance.gamifiedtrading.exception.NotFoundException("Portfolio not found");
        }
        // find asset
        if (!p.getAssets().containsKey(assetId)) {
            throw new com.trovefinance.gamifiedtrading.exception.AssetNotFoundException("Asset not found in portfolio");
        }
        long held = p.getAssets().get(assetId).getQuantity();
        if (quantity > held) throw new com.trovefinance.gamifiedtrading.exception.BadRequestException("Cannot sell more than held quantity");
        Double price = p.getAssets().get(assetId).getPrice();
        // reduce quantity
        p.removeAssetQuantity(assetId, quantity);
        p.depositCash(price * quantity);
        onTradeCompleted(u);
        logger.info("sellAsset completed user={}, asset={}, qty={}", userId, assetId, quantity);
    }

    private void onTradeCompleted(User u) {
        // 1 gem per trade
        u.incrementTradeCount();
        u.addGems(1);

        // milestone bonuses
        int trades = u.getTradeCount();
        if (trades == 5) u.addGems(5);
        if (trades == 10) u.addGems(10);

        // Bonus feature: trading streaks (3 consecutive trades = +3 gems)
        u.incrementStreak();
        if (u.getStreakCount() >= 3) {
            u.addGems(3);
            u.resetStreak();
        }

        leaderboard.updateRanks();
    }

    public String getUserStats(String userId) {
        User u = userRepository.findById(userId);
        Portfolio p = portfolioRepository.findByUserId(userId);
        if (u == null) return "User not found";
        StringBuilder sb = new StringBuilder();
        sb.append(u.toString());
        if (p != null) sb.append(" portfolioValue=").append(String.format("%.2f", p.getPortfolioValue()));
        return sb.toString();
    }

    public List<User> getTopUsers(int n) {
        return leaderboard.getTopN(n);
    }

    // Expose internal structures for tests
    public Map<String, User> getUsers() { return userRepository.asMap(); }
    public Map<String, Portfolio> getPortfolios() { return portfolioRepository.asMapOfPrimary(); }
}
