package com.crx.crxgames.core.timing;

public class TierDelayManager {
    public static final long DELAY_DIAMOND = 800L;
    public static final long DELAY_GOLD = 2500L;
    public static final long DELAY_SILVER = 4000L;

    private long lastChatMessageSentTime = 0L;

    public long calculateDelayMs(boolean useCustomDelay, double customDelaySeconds, String tier) {
        if (useCustomDelay) {
            return Math.max(0L, Math.round(customDelaySeconds * 1000.0));
        }
        return getDefaultDelayForTier(tier);
    }

    public static long getDefaultDelayForTier(String tier) {
        if (tier == null) return DELAY_DIAMOND;
        return switch (tier.toUpperCase()) {
            case "DIAMOND" -> DELAY_DIAMOND;
            case "GOLD" -> DELAY_GOLD;
            case "SILVER" -> DELAY_SILVER;
            default -> DELAY_DIAMOND;
        };
    }

    public synchronized void recordChatMessageSent() {
        this.lastChatMessageSentTime = System.currentTimeMillis();
    }

    public synchronized long getTimeSinceLastChatMs() {
        return System.currentTimeMillis() - this.lastChatMessageSentTime;
    }

    public synchronized boolean isChatOnCooldown() {
        return System.currentTimeMillis() - this.lastChatMessageSentTime < 2500L;
    }
}
