package com.trovefinance.gamifiedtrading.repository;

import com.trovefinance.gamifiedtrading.model.User;
import org.springframework.stereotype.Repository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class UserRepository {
    private static final Logger logger = LoggerFactory.getLogger(UserRepository.class);
    private final Map<String, User> users = new ConcurrentHashMap<>();

    public void save(User u) { users.put(u.getUserId(), u); logger.debug("User saved: {} ({})", u.getUsername(), u.getUserId()); }

    public User findById(String id) { return users.get(id); }

    public Collection<User> findAll() { return users.values(); }

    public User findByUsername(String username) {
        if (username == null) return null;
        for (User u : users.values()) {
            if (username.equals(u.getUsername())) return u;
        }
        logger.trace("findByUsername: no user found for {}", username);
        return null;
    }

    public Map<String, User> asMap() { return users; }
}
