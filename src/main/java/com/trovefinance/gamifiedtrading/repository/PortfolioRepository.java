package com.trovefinance.gamifiedtrading.repository;

import com.trovefinance.gamifiedtrading.model.Portfolio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class PortfolioRepository {
    private static final Logger logger = LoggerFactory.getLogger(PortfolioRepository.class);
    // Map userId -> (map of portfolioId -> Portfolio)
    private final Map<String, Map<String, Portfolio>> portfoliosByUser = new ConcurrentHashMap<>();

    public void save(Portfolio p) {
        portfoliosByUser.computeIfAbsent(p.getUserId(), k -> new ConcurrentHashMap<>()).put(p.getPortfolioId(), p);
        logger.debug("Portfolio saved: {} for user {}", p.getPortfolioId(), p.getUserId());
    }

    // Backwards-compatible: return the "primary" portfolio for the user (first one)
    public Portfolio findByUserId(String userId) {
        Map<String, Portfolio> m = portfoliosByUser.get(userId);
        if (m == null || m.isEmpty()) return null;
        return m.values().iterator().next();
    }

    public Collection<Portfolio> findAllByUserId(String userId) {
        Map<String, Portfolio> m = portfoliosByUser.get(userId);
        if (m == null) return Collections.emptyList();
        return Collections.unmodifiableCollection(m.values());
    }

    public int countByUserId(String userId) {
        Map<String, Portfolio> m = portfoliosByUser.get(userId);
        return m == null ? 0 : m.size();
    }

    public Portfolio findById(String portfolioId) {
        for (Map<String, Portfolio> inner : portfoliosByUser.values()) {
            Portfolio p = inner.get(portfolioId);
            if (p != null) return p;
        }
        return null;
    }

    // Return a map of userId -> primary portfolio for compatibility with existing tests
    public Map<String, Portfolio> asMapOfPrimary() {
        Map<String, Portfolio> out = new ConcurrentHashMap<>();
        for (Map.Entry<String, Map<String, Portfolio>> e : portfoliosByUser.entrySet()) {
            Map<String, Portfolio> inner = e.getValue();
            if (inner != null && !inner.isEmpty()) out.put(e.getKey(), inner.values().iterator().next());
        }
        return out;
    }
}
