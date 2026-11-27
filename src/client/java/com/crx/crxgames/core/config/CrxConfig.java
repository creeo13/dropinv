package com.crx.crxgames.core.config;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.BufferedReader;
import java.util.HashMap;
import java.util.Map;

public class CrxConfig {
    private String tier = "DIAMOND";
    private boolean useCustomDelay = false;
    private double customDelaySeconds = 0.0;
    private boolean enabled = true;
    private boolean panicMode = false;
    private boolean predictiveRadar = true;
    private int warningThresholdSeconds = 20;
    private String primaryColor = "#00FFAA";
    private String shadowColor = "#003322";
    private boolean shadowEnabled = true;
    private Map<String, Boolean> gameTypeToggles = new HashMap<>();

    public CrxConfig() {
        this.gameTypeToggles.put("unscramble", true);
        this.gameTypeToggles.put("fillGaps", true);
        this.gameTypeToggles.put("reverse", true);
        this.gameTypeToggles.put("trivia", true);
        this.gameTypeToggles.put("math", true);
        this.gameTypeToggles.put("typeLiteral", true);
        this.gameTypeToggles.put("guessTheNumber", true);
    }

    public String getTier() {
        return this.tier != null ? this.tier.toUpperCase() : "DIAMOND";
    }

    public void setTier(String tier) {
        if (tier != null) {
            String t = tier.trim().toUpperCase();
            if (t.equals("DIAMOND") || t.equals("GOLD") || t.equals("SILVER")) {
                this.tier = t;
            }
        }
    }

    public boolean isUseCustomDelay() {
        return this.useCustomDelay;
    }

    public void setUseCustomDelay(boolean useCustomDelay) {
        this.useCustomDelay = useCustomDelay;
    }

    public double getCustomDelaySeconds() {
        return this.customDelaySeconds;
    }

    public void setCustomDelaySeconds(double customDelaySeconds) {
        this.customDelaySeconds = Math.max(0.0, customDelaySeconds);
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isPanicMode() {
        return this.panicMode;
    }

    public void setPanicMode(boolean panicMode) {
        this.panicMode = panicMode;
    }

    public boolean isPredictiveRadar() {
        return this.predictiveRadar;
    }

    public void setPredictiveRadar(boolean predictiveRadar) {
        this.predictiveRadar = predictiveRadar;
    }

    public int getWarningThresholdSeconds() {
        return this.warningThresholdSeconds;
    }

    public void setWarningThresholdSeconds(int warningThresholdSeconds) {
        this.warningThresholdSeconds = warningThresholdSeconds;
    }

    public String getPrimaryColor() {
        return this.primaryColor != null && this.primaryColor.matches("^#[0-9a-fA-F]{6}$") ? this.primaryColor : "#00FFAA";
    }

    public void setPrimaryColor(String primaryColor) {
        if (primaryColor != null && primaryColor.matches("^#[0-9a-fA-F]{6}$")) {
            this.primaryColor = primaryColor;
        }
    }

    public String getShadowColor() {
        return this.shadowColor != null && this.shadowColor.matches("^#[0-9a-fA-F]{6}$") ? this.shadowColor : "#003322";
    }

    public void setShadowColor(String shadowColor) {
        if (shadowColor != null && shadowColor.matches("^#[0-9a-fA-F]{6}$")) {
            this.shadowColor = shadowColor;
        }
    }

    public boolean isShadowEnabled() {
        return this.shadowEnabled;
    }

    public void setShadowEnabled(boolean shadowEnabled) {
        this.shadowEnabled = shadowEnabled;
    }

    public boolean isGameTypeEnabled(String configKey) {
        if (configKey == null) return false;
        for (Map.Entry<String, Boolean> entry : this.gameTypeToggles.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(configKey)) {
                return entry.getValue();
            }
        }
        return true;
    }

    public void setGameTypeEnabled(String configKey, boolean enabled) {
        if (configKey != null) {
            for (String existingKey : this.gameTypeToggles.keySet()) {
                if (existingKey.equalsIgnoreCase(configKey)) {
                    this.gameTypeToggles.put(existingKey, enabled);
                    return;
                }
            }
            this.gameTypeToggles.put(configKey, enabled);
        }
    }

    public Map<String, Boolean> getGameTypeToggles() {
        return this.gameTypeToggles;
    }
}
