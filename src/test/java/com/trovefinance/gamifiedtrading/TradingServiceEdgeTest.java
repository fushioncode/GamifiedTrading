package com.trovefinance.gamifiedtrading;

import com.trovefinance.gamifiedtrading.exception.AssetNotFoundException;
import com.trovefinance.gamifiedtrading.exception.InsufficientFundsException;
import com.trovefinance.gamifiedtrading.model.User;
import com.trovefinance.gamifiedtrading.repository.PortfolioRepository;
import com.trovefinance.gamifiedtrading.repository.UserRepository;
import com.trovefinance.gamifiedtrading.service.LeaderboardService;
import com.trovefinance.gamifiedtrading.service.TradingService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TradingServiceEdgeTest {

    @Test
    void insufficientFundsThrows() {
        UserRepository ur = new UserRepository();
        PortfolioRepository pr = new PortfolioRepository();
        LeaderboardService lb = new LeaderboardService(ur);
        TradingService svc = new TradingService(ur, pr, lb);
        String u = svc.createUser("u1");
        svc.createPortfolio(u);
        // set a tiny cash balance to trigger insufficient
        svc.getPortfolios().get(u).withdrawCash(99999.0);
        assertThrows(InsufficientFundsException.class, () -> svc.buyAsset(u, "X", "X", 1000.0, 1));
    }

    @Test
    void oversellThrows() {
        UserRepository ur2 = new UserRepository();
        PortfolioRepository pr2 = new PortfolioRepository();
        LeaderboardService lb2 = new LeaderboardService(ur2);
        TradingService svc = new TradingService(ur2, pr2, lb2);
        String u = svc.createUser("u2");
        svc.createPortfolio(u);
        svc.addAssetToPortfolio(u, "A", "A", 10.0, 1);
        org.junit.jupiter.api.Assertions.assertThrows(com.trovefinance.gamifiedtrading.exception.BadRequestException.class, () -> svc.sellAsset(u, "A", 2));
    }

    @Test
    void sellingNonexistentAssetThrows() {
        UserRepository ur3 = new UserRepository();
        PortfolioRepository pr3 = new PortfolioRepository();
        LeaderboardService lb3 = new LeaderboardService(ur3);
        TradingService svc = new TradingService(ur3, pr3, lb3);
        String u = svc.createUser("u3");
        svc.createPortfolio(u);
        assertThrows(AssetNotFoundException.class, () -> svc.sellAsset(u, "NOPE", 1));
    }

    @Test
    void tiedRanksShareSameRank() {
        UserRepository ur4 = new UserRepository();
        PortfolioRepository pr4 = new PortfolioRepository();
        LeaderboardService lb4 = new LeaderboardService(ur4);
        TradingService svc = new TradingService(ur4, pr4, lb4);
        String a = svc.createUser("a");
        String b = svc.createUser("b");
        svc.createPortfolio(a); svc.createPortfolio(b);
        // give both same gems
        for (int i=0;i<3;i++) svc.buyAsset(a, "X"+i, "X", 1.0, 1);
        for (int i=0;i<3;i++) svc.buyAsset(b, "Y"+i, "Y", 1.0, 1);
        assertEquals(svc.getUsers().get(a).getGemCount(), svc.getUsers().get(b).getGemCount());
        assertEquals(svc.getUsers().get(a).getRank(), svc.getUsers().get(b).getRank());
    }
}
