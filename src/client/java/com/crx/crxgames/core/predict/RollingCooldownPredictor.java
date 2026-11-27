package com.crx.crxgames.core.predict;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class RollingCooldownPredictor {
    private static final int MAX_HISTORY = 8;
    private static final long MIN_VALID_INTERVAL_MS = 60000L;
    private static final long MAX_VALID_INTERVAL_MS = 900000L;
    private static final long DEFAULT_FALLBACK_INTERVAL_MS = 300000L;
    private final List<Long> gameTimestamps = new ArrayList<>();
    private long lastWarningSentAt = 0L;
    private boolean alreadyWarnedThisRound = false;

    public synchronized void recordGameHeader(long timestampMs) {
        this.gameTimestamps.add(timestampMs);
        if (this.gameTimestamps.size() > MAX_HISTORY) {
            this.gameTimestamps.remove(0);
        }
        this.alreadyWarnedThisRound = false;
    }

    public synchronized long getEstimatedIntervalMs() {
        if (this.gameTimestamps.size() < 2) {
            return DEFAULT_FALLBACK_INTERVAL_MS;
        }
        List<Long> intervals = new ArrayList<>();
        for (int i = 1; i < this.gameTimestamps.size(); ++i) {
            long diff = this.gameTimestamps.get(i) - this.gameTimestamps.get(i - 1);
            if (diff >= MIN_VALID_INTERVAL_MS && diff <= MAX_VALID_INTERVAL_MS) {
                intervals.add(diff);
            }
        }
        if (intervals.isEmpty()) {
            return DEFAULT_FALLBACK_INTERVAL_MS;
        }
        long sum = 0L;
        for (Long val : intervals) {
            sum += val;
        }
        return sum / (long) intervals.size();
    }

    public synchronized long getPredictedNextGameTimeMs() {
        if (this.gameTimestamps.isEmpty()) {
            return System.currentTimeMillis() + DEFAULT_FALLBACK_INTERVAL_MS;
        }
        long lastGame = this.gameTimestamps.get(this.gameTimestamps.size() - 1);
        long avgInterval = this.getEstimatedIntervalMs();
        long now = System.currentTimeMillis();
        long predicted;
        for (predicted = lastGame + avgInterval; predicted < now && avgInterval > 0L; predicted += avgInterval) {
        }
        return predicted;
    }

    public synchronized long getSecondsRemaining() {
        long next = this.getPredictedNextGameTimeMs();
        long diff = next - System.currentTimeMillis();
        return Math.max(0L, Math.round((double) diff / 1000.0));
    }

    public synchronized boolean shouldTriggerWarning(long thresholdSeconds) {
        long sec = this.getSecondsRemaining();
        long now = System.currentTimeMillis();
        if (sec > 0L && sec <= thresholdSeconds && !this.alreadyWarnedThisRound && now - this.lastWarningSentAt > 15000L) {
            this.alreadyWarnedThisRound = true;
            this.lastWarningSentAt = now;
            return true;
        }
        return false;
    }

    public synchronized int getSampleCount() {
        return this.gameTimestamps.size();
    }
}
