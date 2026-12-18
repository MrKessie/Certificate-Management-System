package com.cms.Service;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts attempts per key (for example "verify:" + IP address) in a sliding time window, in memory.
 * Used on the public pages so codes and accounts cannot be guessed at speed.
 */
@Component
public class RateLimiter {

    private final Map<String, Deque<Long>> attempts = new ConcurrentHashMap<>();

    /**
     * Records an attempt and says whether it is allowed.
     *
     * @return false if the key already used up its limit in the window
     */
    public boolean tryAcquire(String key, int limit, Duration window) {
        long now = System.currentTimeMillis();
        long oldest = now - window.toMillis();
        Deque<Long> times = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && times.peekFirst() < oldest) {
                times.pollFirst();
            }
            if (times.size() >= limit) {
                return false;
            }
            times.addLast(now);
        }
        if (attempts.size() > 10_000) {
            // Drop keys that have gone quiet so the map cannot grow without bound
            attempts.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    return e.getValue().isEmpty() || e.getValue().peekLast() < oldest;
                }
            });
        }
        return true;
    }
}
