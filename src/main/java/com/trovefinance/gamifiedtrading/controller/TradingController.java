package com.trovefinance.gamifiedtrading.controller;

import com.trovefinance.gamifiedtrading.api.dto.SellRequest;
import com.trovefinance.gamifiedtrading.api.dto.TradeRequest;
import com.trovefinance.gamifiedtrading.api.dto.UserResponse;
import com.trovefinance.gamifiedtrading.model.User;
import com.trovefinance.gamifiedtrading.service.PortfolioAnalyticsService;
import com.trovefinance.gamifiedtrading.service.TradingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class TradingController {

    private static final Logger logger = LoggerFactory.getLogger(TradingController.class);

    private final TradingService svc;
    private final PortfolioAnalyticsService analyticsSvc;

    public TradingController(TradingService svc, PortfolioAnalyticsService analyticsSvc) {
        this.svc = svc;
        this.analyticsSvc = analyticsSvc;
    }

    @PostMapping("/users")
    public ResponseEntity<com.trovefinance.gamifiedtrading.api.dto.UserResponse> createUser(@RequestParam String username) {
        logger.info("createUser called with username={}", username);
        String id = svc.createUser(username);
        com.trovefinance.gamifiedtrading.api.dto.UserResponse r = new com.trovefinance.gamifiedtrading.api.dto.UserResponse();
        r.userId = id;
        r.username = username;
        r.gemCount = 0;
        r.rank = 0;
        r.portfolioValue = 0.0;
        return ResponseEntity.created(org.springframework.web.util.UriComponentsBuilder.fromPath("/api/users/{id}").buildAndExpand(id).toUri())
                .body(r);
    }

    @PostMapping("/users/{userId}/portfolio")
    public ResponseEntity<com.trovefinance.gamifiedtrading.api.dto.PortfolioResponse> createPortfolio(@PathVariable String userId) {
        logger.info("createPortfolio called for userId={}", userId);
        String portfolioId = svc.createPortfolio(userId);
        logger.info("created portfolio {} for user {}", portfolioId, userId);
        // Build response DTO
        com.trovefinance.gamifiedtrading.model.Portfolio p = svc.getPortfolioById(portfolioId);
        com.trovefinance.gamifiedtrading.api.dto.PortfolioResponse resp = new com.trovefinance.gamifiedtrading.api.dto.PortfolioResponse();
        resp.portfolioId = p.getPortfolioId();
        resp.userId = p.getUserId();
        resp.cashBalance = p.getCashBalance();
        resp.assets = p.getAssets().values().stream().map(a -> {
            com.trovefinance.gamifiedtrading.api.dto.AssetResponse ar = new com.trovefinance.gamifiedtrading.api.dto.AssetResponse();
            ar.assetId = a.getAssetId();
            ar.name = a.getName();
            ar.price = a.getPrice();
            ar.quantity = a.getQuantity();
            ar.averageCost = a.getAverageCost();
            return ar;
        }).collect(Collectors.toList());

        return ResponseEntity.created(org.springframework.web.util.UriComponentsBuilder.fromPath("/api/users/{userId}/portfolio/{pid}")
            .buildAndExpand(userId, portfolioId).toUri()).body(resp);
    }

    @PostMapping("/users/{userId}/portfolio/assets")
    public ResponseEntity<com.trovefinance.gamifiedtrading.api.dto.PortfolioResponse> addAsset(@PathVariable String userId, @RequestBody TradeRequest req) {
        logger.info("addAsset called userId={}, assetId={}, qty={} @ {}", userId, req.assetId, req.quantity, req.price);
        svc.addAssetToPortfolio(userId, req.assetId, req.name, req.price, req.quantity);
        // return updated primary portfolio
        com.trovefinance.gamifiedtrading.model.Portfolio p = svc.getPortfolios().get(userId);
        if (p == null) return ResponseEntity.notFound().build();
        com.trovefinance.gamifiedtrading.api.dto.PortfolioResponse resp = new com.trovefinance.gamifiedtrading.api.dto.PortfolioResponse();
        resp.portfolioId = p.getPortfolioId();
        resp.userId = p.getUserId();
        resp.cashBalance = p.getCashBalance();
        resp.assets = p.getAssets().values().stream().map(a -> {
            com.trovefinance.gamifiedtrading.api.dto.AssetResponse ar = new com.trovefinance.gamifiedtrading.api.dto.AssetResponse();
            ar.assetId = a.getAssetId();
            ar.name = a.getName();
            ar.price = a.getPrice();
            ar.quantity = a.getQuantity();
            ar.averageCost = a.getAverageCost();
            return ar;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(resp);
    }

    @DeleteMapping("/users/{userId}/portfolio/assets/{assetId}")
    public ResponseEntity<com.trovefinance.gamifiedtrading.api.dto.PortfolioResponse> removeAsset(@PathVariable String userId, @PathVariable String assetId, @RequestParam long quantity) {
        com.trovefinance.gamifiedtrading.model.Portfolio p = svc.getPortfolios().get(userId);
        if (p == null) return ResponseEntity.notFound().build();
        p.removeAssetQuantity(assetId, quantity);
        com.trovefinance.gamifiedtrading.api.dto.PortfolioResponse resp = new com.trovefinance.gamifiedtrading.api.dto.PortfolioResponse();
        resp.portfolioId = p.getPortfolioId();
        resp.userId = p.getUserId();
        resp.cashBalance = p.getCashBalance();
        resp.assets = p.getAssets().values().stream().map(a -> {
            com.trovefinance.gamifiedtrading.api.dto.AssetResponse ar = new com.trovefinance.gamifiedtrading.api.dto.AssetResponse();
            ar.assetId = a.getAssetId();
            ar.name = a.getName();
            ar.price = a.getPrice();
            ar.quantity = a.getQuantity();
            ar.averageCost = a.getAverageCost();
            return ar;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/users/{userId}/trade/buy")
    public ResponseEntity<com.trovefinance.gamifiedtrading.api.dto.UserResponse> buy(@PathVariable String userId, @RequestBody TradeRequest req) {
        logger.info("buy called userId={}, assetId={}, qty={} @ {}", userId, req.assetId, req.quantity, req.price);
        svc.buyAsset(userId, req.assetId, req.name, req.price, req.quantity);
        // return updated user stats
        com.trovefinance.gamifiedtrading.model.User u = svc.getUsers().get(userId);
        if (u == null) return ResponseEntity.notFound().build();
        com.trovefinance.gamifiedtrading.api.dto.UserResponse r = new com.trovefinance.gamifiedtrading.api.dto.UserResponse();
        r.userId = u.getUserId();
        r.username = u.getUsername();
        r.gemCount = u.getGemCount();
        r.rank = u.getRank();
        r.portfolioValue = svc.getPortfolios().getOrDefault(userId, null) != null ? svc.getPortfolios().get(userId).getPortfolioValue() : 0.0;
        logger.debug("post-buy stats for user {}: {}", userId, r);
        return ResponseEntity.ok(r);
    }

    @PostMapping("/users/{userId}/trade/sell")
    public ResponseEntity<com.trovefinance.gamifiedtrading.api.dto.UserResponse> sell(@PathVariable String userId, @RequestBody SellRequest req) {
        logger.info("sell called userId={}, assetId={}, qty={}", userId, req.assetId, req.quantity);
        svc.sellAsset(userId, req.assetId, req.quantity);
        com.trovefinance.gamifiedtrading.model.User u = svc.getUsers().get(userId);
        if (u == null) return ResponseEntity.notFound().build();
        com.trovefinance.gamifiedtrading.api.dto.UserResponse r = new com.trovefinance.gamifiedtrading.api.dto.UserResponse();
        r.userId = u.getUserId();
        r.username = u.getUsername();
        r.gemCount = u.getGemCount();
        r.rank = u.getRank();
        r.portfolioValue = svc.getPortfolios().getOrDefault(userId, null) != null ? svc.getPortfolios().get(userId).getPortfolioValue() : 0.0;
        logger.debug("post-sell stats for user {}: {}", userId, r);
        return ResponseEntity.ok(r);
    }

    @GetMapping("/users/{userId}/stats")
    public ResponseEntity<UserResponse> stats(@PathVariable String userId) {
        User u = svc.getUsers().get(userId);
        if (u == null) return ResponseEntity.notFound().build();
        UserResponse r = new UserResponse();
        r.userId = u.getUserId();
        r.username = u.getUsername();
        r.gemCount = u.getGemCount();
        r.rank = u.getRank();
        r.portfolioValue = svc.getPortfolios().getOrDefault(userId, null) != null ? svc.getPortfolios().get(userId).getPortfolioValue() : 0.0;
        return ResponseEntity.ok(r);
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<UserResponse>> leaderboard(@RequestParam(defaultValue = "10") int top) {
        List<User> users = svc.getTopUsers(top);
        List<UserResponse> out = users.stream().map(u -> {
            UserResponse r = new UserResponse();
            r.userId = u.getUserId();
            r.username = u.getUsername();
            r.gemCount = u.getGemCount();
            r.rank = u.getRank();
            r.portfolioValue = svc.getPortfolios().getOrDefault(u.getUserId(), null) != null ? svc.getPortfolios().get(u.getUserId()).getPortfolioValue() : 0.0;
            return r;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(out);
    }

    @GetMapping("/users/{userId}/analytics")
    public ResponseEntity<PortfolioAnalyticsService.PortfolioAnalytics> analytics(@PathVariable String userId) {
        PortfolioAnalyticsService.PortfolioAnalytics a = analyticsSvc.getAnalytics(userId);
        if (a == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(a);
    }
}
