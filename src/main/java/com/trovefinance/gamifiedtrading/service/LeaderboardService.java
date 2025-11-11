package com.trovefinance.gamifiedtrading.service;

import com.trovefinance.gamifiedtrading.model.User;
import com.trovefinance.gamifiedtrading.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class LeaderboardService {
    private static final Logger logger = LoggerFactory.getLogger(LeaderboardService.class);
    private final UserRepository userRepository;

    public LeaderboardService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void updateRanks() {
        logger.debug("Updating leaderboard ranks");
        List<User> sorted = userRepository.findAll().stream()
                .sorted(Comparator.comparingInt(User::getGemCount).reversed())
                .collect(Collectors.toList());

        int prevGems = Integer.MIN_VALUE;
        int prevRank = 0;
        for (int i = 0; i < sorted.size(); i++) {
            User u = sorted.get(i);
            if (i == 0) {
                prevGems = u.getGemCount();
                prevRank = 1;
                u.setRank(1);
            } else {
                if (u.getGemCount() == prevGems) {
                    u.setRank(prevRank);
                } else {
                    int rank = i + 1; // standard competition ranking (1224)
                    u.setRank(rank);
                    prevRank = rank;
                    prevGems = u.getGemCount();
                }
            }
        }
        logger.debug("Leaderboard updated for {} users", sorted.size());
    }

    public List<User> getTopN(int n) {
        return userRepository.findAll().stream()
                .sorted(Comparator.comparingInt(User::getGemCount).reversed())
                .limit(n)
                .collect(Collectors.toList());
    }
}
