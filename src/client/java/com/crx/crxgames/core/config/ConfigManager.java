package com.crx.crxgames.core.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.BufferedReader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ConfigManager {
    private static CrxConfig config = new CrxConfig();
    private static File configFile;

    public static void init() {
        try {
            configFile = FabricLoader.getInstance().getConfigDir().resolve("crxgames.json").toFile();
        } catch (Exception e) {
            configFile = new File("config/crxgames.json");
        }
        load();
    }

    public static CrxConfig getConfig() {
        if (config == null) {
            config = new CrxConfig();
        }
        return config;
    }

    public static void load() {
        if (configFile == null || !configFile.exists()) {
            save();
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(configFile))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            String json = sb.toString();
            String tier = extractStringField(json, "tier");
            if (tier != null) config.setTier(tier);

            String customDelay = extractField(json, "customDelaySeconds");
            if (customDelay != null) {
                try { config.setCustomDelaySeconds(Double.parseDouble(customDelay)); } catch (Exception ignored) {}
            }

            String useCustom = extractField(json, "useCustomDelay");
            if (useCustom != null) {
                config.setUseCustomDelay(Boolean.parseBoolean(useCustom));
            } else {
                config.setUseCustomDelay(config.getCustomDelaySeconds() > 0.0);
            }

            String enabled = extractField(json, "enabled");
            if (enabled != null) config.setEnabled(Boolean.parseBoolean(enabled));

            String panic = extractField(json, "panicMode");
            if (panic != null) config.setPanicMode(Boolean.parseBoolean(panic));

            String radar = extractField(json, "predictiveRadar");
            if (radar != null) config.setPredictiveRadar(Boolean.parseBoolean(radar));

            String warnSec = extractField(json, "warningThresholdSeconds");
            if (warnSec != null) {
                try { config.setWarningThresholdSeconds(Integer.parseInt(warnSec)); } catch (Exception ignored) {}
            }

            String pColor = extractStringField(json, "primaryColor");
            if (pColor != null) config.setPrimaryColor(pColor);

            String sColor = extractStringField(json, "shadowColor");
            if (sColor != null) config.setShadowColor(sColor);

            String shadow = extractField(json, "shadowEnabled");
            if (shadow != null) config.setShadowEnabled(Boolean.parseBoolean(shadow));

        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            if (configFile == null) {
                configFile = new File("config/crxgames.json");
            }
            if (configFile.getParentFile() != null && !configFile.getParentFile().exists()) {
                configFile.getParentFile().mkdirs();
            }
            try (FileWriter writer = new FileWriter(configFile)) {
                StringBuilder sb = new StringBuilder();
                sb.append("{\n");
                sb.append("  \"tier\": \"").append(config.getTier()).append("\",\n");
                sb.append("  \"useCustomDelay\": ").append(config.isUseCustomDelay()).append(",\n");
                sb.append("  \"customDelaySeconds\": ").append(config.getCustomDelaySeconds()).append(",\n");
                sb.append("  \"enabled\": ").append(config.isEnabled()).append(",\n");
                sb.append("  \"panicMode\": ").append(config.isPanicMode()).append(",\n");
                sb.append("  \"predictiveRadar\": ").append(config.isPredictiveRadar()).append(",\n");
                sb.append("  \"warningThresholdSeconds\": ").append(config.getWarningThresholdSeconds()).append(",\n");
                sb.append("  \"primaryColor\": \"").append(config.getPrimaryColor()).append("\",\n");
                sb.append("  \"shadowColor\": \"").append(config.getShadowColor()).append("\",\n");
                sb.append("  \"shadowEnabled\": ").append(config.isShadowEnabled()).append("\n");
                sb.append("}\n");
                writer.write(sb.toString());
            }
        } catch (Exception ignored) {
        }
    }

    private static String extractStringField(String json, String field) {
        String pattern = "\"" + field + "\"\\s*:\\s*\"([^\"]*)\"";
        Matcher m = Pattern.compile(pattern).matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private static String extractField(String json, String field) {
        String pattern = "\"" + field + "\"\\s*:\\s*([^,}\\]\\s]+)";
        Matcher m = Pattern.compile(pattern).matcher(json);
        return m.find() ? m.group(1).replace("\"", "") : null;
    }
}
