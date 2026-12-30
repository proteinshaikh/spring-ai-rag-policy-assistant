package com.zeeshan.policy;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Counts questions per visitor per minute, and for the whole site per day (UTC). The daily total
 * protects the AI quota even if a visitor fakes their address. Counts are in memory, so they reset
 * on restart and only work for a single instance.
 */
@Component
class RateLimiter {

    enum Result {ALLOWED, VISITOR_LIMIT, DAILY_LIMIT}

    private final boolean enabled;
    private final int perVisitorPerMinute;
    private final int totalPerDay;
    private final Clock clock;

    private final Map<String, Integer> visitorCounts = new HashMap<>();
    private long minute;
    private LocalDate day;
    private int dayCount;

    @Autowired
    RateLimiter(@Value("${app.rate-limit.enabled}") boolean enabled,
                @Value("${app.rate-limit.per-visitor-per-minute:5}") int perVisitorPerMinute,
                @Value("${app.rate-limit.total-per-day:200}") int totalPerDay) {
        this(enabled, perVisitorPerMinute, totalPerDay, Clock.systemUTC());
    }

    RateLimiter(boolean enabled, int perVisitorPerMinute, int totalPerDay, Clock clock) {
        this.enabled = enabled;
        this.perVisitorPerMinute = perVisitorPerMinute;
        this.totalPerDay = totalPerDay;
        this.clock = clock;
    }

    synchronized Result tryAcquire(String visitor) {
        if (!enabled) {
            return Result.ALLOWED;
        }
        var today = LocalDate.now(clock);
        if (!today.equals(day)) {
            day = today;
            dayCount = 0;
        }
        long thisMinute = clock.millis() / 60_000;
        if (thisMinute != minute) {
            minute = thisMinute;
            visitorCounts.clear();
        }
        if (dayCount >= totalPerDay) {
            return Result.DAILY_LIMIT;
        }
        if (visitorCounts.getOrDefault(visitor, 0) >= perVisitorPerMinute) {
            return Result.VISITOR_LIMIT;
        }
        visitorCounts.merge(visitor, 1, Integer::sum);
        dayCount++;
        return Result.ALLOWED;
    }
}
