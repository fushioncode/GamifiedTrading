package com.trovefinance.gamifiedtrading;

import com.trovefinance.gamifiedtrading.model.User;
import com.trovefinance.gamifiedtrading.repository.PortfolioRepository;
import com.trovefinance.gamifiedtrading.repository.UserRepository;
import com.trovefinance.gamifiedtrading.service.LeaderboardService;
import com.trovefinance.gamifiedtrading.service.TradingService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TradingServiceTest {

    @Test
    void testTradingAndGemsAndRanking() {
        UserRepository ur = new UserRepository();
        PortfolioRepository pr = new PortfolioRepository();
        LeaderboardService lb = new LeaderboardService(ur);
        TradingService svc = new TradingService(ur, pr, lb);
        String a = svc.createUser("alice");
        String b = svc.createUser("bob");
        svc.createPortfolio(a);
        svc.createPortfolio(b);

        // alice makes 5 trades -> should earn 1 per trade + 5 bonus at 5th
        for (int i = 0; i < 5; i++) {
            svc.buyAsset(a, "ASSET", "Asset", 10.0, 1);
        }

        // bob makes 2 trades
        svc.buyAsset(b, "ASSET2", "Asset2", 20.0, 1);
        svc.sellAsset(b, "ASSET2", 1);

        // validate gem counts
        User ua = svc.getUsers().get(a);
        User ub = svc.getUsers().get(b);
        // alice: 5 trades => 5 (per-trade) + 5 milestone bonus + 3 streak bonus = 13
        assertEquals(13, ua.getGemCount());
        // bob: 2 trades => 2 gems
        assertEquals(2, ub.getGemCount());

        // ranking: alice should be rank 1, bob rank 2
        List<User> top = svc.getTopUsers(10);
        assertEquals(2, top.size());
        assertEquals("alice", svc.getUsers().get(top.get(0).getUserId()).getUsername());

        assertEquals(1, svc.getUsers().get(a).getRank());
        assertEquals(2, svc.getUsers().get(b).getRank());
    }
}
