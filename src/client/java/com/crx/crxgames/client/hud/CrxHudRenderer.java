package com.crx.crxgames.client.hud;

import com.crx.crxgames.core.config.ConfigManager;
import net.minecraft.client.Minecraft;

public class CrxHudRenderer {
    private static final CrxHudRenderer INSTANCE = new CrxHudRenderer();

    public static CrxHudRenderer getInstance() {
        return INSTANCE;
    }

    public static String getPrefix() {
        String color = ConfigManager.getConfig().getPrimaryColor();
        return "<" + color + "><b>[CrxGames]</b></> ";
    }

    public void sendClientMessage(String message, boolean overlay) {
        try {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.player != null) {
                if (client.isSameThread()) {
                    client.player.displayClientMessage(MessageFormatter.format(message), overlay);
                } else {
                    client.execute(() -> client.player.displayClientMessage(MessageFormatter.format(message), overlay));
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void renderWarning(long secondsRemaining) {
        String prefix = getPrefix();
        String chatMsg = prefix + "<#FFFFFF>Next round in about <#55FFFF>" + secondsRemaining + "s<#FFFFFF>. Get ready!";
        String actionbarMsg = "<#55FFFF>\u26a1 " + prefix + "<#55FFFF>Next round in ~" + secondsRemaining + "s";
        this.sendClientMessage(chatMsg, false);
        this.sendClientMessage(actionbarMsg, true);
    }
}
