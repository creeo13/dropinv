package com.crx.crxgames.client.command;

import com.crx.crxgames.client.CrxGamesClient;
import com.crx.crxgames.client.hud.CrxHudRenderer;
import com.crx.crxgames.core.config.CrxConfig;
import com.crx.crxgames.core.config.ConfigManager;
import com.crx.crxgames.core.model.DetectedGame;
import com.crx.crxgames.core.solver.LocalSolver;
import com.crx.crxgames.core.timing.TierDelayManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.Optional;

public class CrxCommand {
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal("crx")
                .executes(ctx -> {
                    showHelp();
                    return 1;
                })
                .then(ClientCommandManager.literal("help").executes(ctx -> {
                    showHelp();
                    return 1;
                }))
                .then(ClientCommandManager.literal("tier").then(ClientCommandManager.argument("tierName", StringArgumentType.word()).executes(ctx -> {
                    String tierName = StringArgumentType.getString(ctx, "tierName").toUpperCase();
                    CrxConfig config = ConfigManager.getConfig();
                    if (tierName.equals("DIAMOND") || tierName.equals("GOLD") || tierName.equals("SILVER")) {
                        config.setTier(tierName);
                        config.setUseCustomDelay(false);
                        ConfigManager.save();
                        long ms = TierDelayManager.getDefaultDelayForTier(tierName);
                        CrxHudRenderer.getInstance().sendClientMessage(
                                CrxHudRenderer.getPrefix() + "<#5EE29A>Tier preset updated to: <#FFFFFF>" + tierName + " (" + ms + "ms)",
                                false
                        );
                    } else {
                        CrxHudRenderer.getInstance().sendClientMessage(
                                CrxHudRenderer.getPrefix() + "<#FF6B6B>Invalid tier! Use: <#FFFFFF>diamond, gold, silver",
                                false
                        );
                    }
                    return 1;
                })))
                .then(ClientCommandManager.literal("delay").then(ClientCommandManager.argument("seconds", DoubleArgumentType.doubleArg(0.0, 15.0)).executes(ctx -> {
                    double sec = DoubleArgumentType.getDouble(ctx, "seconds");
                    CrxConfig config = ConfigManager.getConfig();
                    config.setCustomDelaySeconds(sec);
                    config.setUseCustomDelay(true);
                    ConfigManager.save();
                    long exactMs = Math.max(0L, Math.round(sec * 1000.0));
                    CrxHudRenderer.getInstance().sendClientMessage(
                            CrxHudRenderer.getPrefix() + "<#5EE29A>Solve delay set to: <#FFFFFF>" + sec + "s (" + exactMs + "ms, exact)",
                            false
                    );
                    return 1;
                })))
                .then(ClientCommandManager.literal("status").executes(ctx -> {
                    showStatus();
                    return 1;
                }))
                .then(ClientCommandManager.literal("panic").executes(ctx -> {
                    CrxConfig config = ConfigManager.getConfig();
                    boolean next = !config.isPanicMode();
                    config.setPanicMode(next);
                    ConfigManager.save();
                    String state = next ? "<#FFD166>Paused. CrxGames is idle." : "<#5EE29A>Resumed. CrxGames is active!";
                    CrxHudRenderer.getInstance().sendClientMessage(CrxHudRenderer.getPrefix() + state, false);
                    return 1;
                }))
                .then(ClientCommandManager.literal("toggle").then(ClientCommandManager.argument("gameType", StringArgumentType.word()).executes(ctx -> {
                    String gt = StringArgumentType.getString(ctx, "gameType").toLowerCase();
                    CrxConfig config = ConfigManager.getConfig();
                    boolean current = config.isGameTypeEnabled(gt);
                    config.setGameTypeEnabled(gt, !current);
                    ConfigManager.save();
                    String state = !current ? "<#5EE29A>ON" : "<#FF6B6B>OFF";
                    CrxHudRenderer.getInstance().sendClientMessage(CrxHudRenderer.getPrefix() + "<#7FFFF0>" + gt + " <#FFFFFF>is now " + state, false);
                    return 1;
                })))
                .then(ClientCommandManager.literal("test").then(ClientCommandManager.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                    String input = StringArgumentType.getString(ctx, "message");
                    CrxHudRenderer.getInstance().sendClientMessage(CrxHudRenderer.getPrefix() + "<#AAAAAA>Testing input: <#FFFFFF>" + input, false);
                    Optional<DetectedGame> detected = CrxGamesClient.getInstance().getClassifier().processChatLine(input);
                    if (detected.isPresent()) {
                        DetectedGame game = detected.get();
                        String ans = LocalSolver.getInstance().solve(game);
                        CrxHudRenderer.getInstance().sendClientMessage(CrxHudRenderer.getPrefix() + "<#5EE29A>Detected: <#7FFFF0>" + game.getType() + " <#5EE29A>-> Solved Answer: <#FFFFFF>" + (ans != null ? ans : "Could not solve"), false);
                    } else {
                        String directAns = LocalSolver.getInstance().solveAutoDetect(input, input);
                        CrxHudRenderer.getInstance().sendClientMessage(CrxHudRenderer.getPrefix() + "<#5EE29A>Auto-Solver Result: <#FFFFFF>" + (directAns != null ? directAns : "No pattern matched"), false);
                    }
                    return 1;
                })))
                .then(ClientCommandManager.literal("solve").then(ClientCommandManager.argument("expression", StringArgumentType.greedyString()).executes(ctx -> {
                    String expr = StringArgumentType.getString(ctx, "expression");
                    String ans = LocalSolver.getInstance().solveAutoDetect(expr, expr);
                    CrxHudRenderer.getInstance().sendClientMessage(CrxHudRenderer.getPrefix() + "<#5EE29A>Direct Solve: <#FFFFFF>" + (ans != null ? ans : "Unable to solve"), false);
                    return 1;
                })))
                .then(ClientCommandManager.literal("theme").then(ClientCommandManager.argument("hexColor", StringArgumentType.word()).executes(ctx -> {
                    String hex = StringArgumentType.getString(ctx, "hexColor").trim();
                    if (!hex.startsWith("#")) hex = "#" + hex;
                    if (!hex.matches("^#[0-9a-fA-F]{6}$")) {
                        CrxHudRenderer.getInstance().sendClientMessage(CrxHudRenderer.getPrefix() + "<#FF6B6B>Invalid hex color! Example: <#FFFFFF>#00FFAA", false);
                        return 1;
                    }
                    CrxConfig config = ConfigManager.getConfig();
                    config.setPrimaryColor(hex);
                    ConfigManager.save();
                    CrxHudRenderer.getInstance().sendClientMessage(CrxHudRenderer.getPrefix() + "<#5EE29A>Theme set to: <" + hex + ">" + hex, false);
                    return 1;
                })));

        dispatcher.register(root);

        // Register alias /crxgame
        LiteralArgumentBuilder<FabricClientCommandSource> alias = ClientCommandManager.literal("crxgame")
                .redirect(dispatcher.getRoot().getChild("crx"));
        dispatcher.register(alias);
    }

    private static void showHelp() {
        CrxHudRenderer hud = CrxHudRenderer.getInstance();
        String color = ConfigManager.getConfig().getPrimaryColor();
        hud.sendClientMessage("<" + color + "><b>━━━━━━━━━━ CrxGames (by creeo13) ━━━━━━━━━━</b>", false);
        hud.sendClientMessage("<#7FFFF0>/crx tier <diamond|gold|silver> <#A0AEC0>Set delay preset (no jitter)", false);
        hud.sendClientMessage("<#7FFFF0>/crx delay <seconds>           <#A0AEC0>Set exact answer delay (e.g. 0, 0.5)", false);
        hud.sendClientMessage("<#7FFFF0>/crx status                   <#A0AEC0>Show active settings and radar", false);
        hud.sendClientMessage("<#7FFFF0>/crx panic                    <#A0AEC0>Instantly pause/resume", false);
        hud.sendClientMessage("<#7FFFF0>/crx toggle <game>            <#A0AEC0>Toggle game type (math, unscramble...)", false);
        hud.sendClientMessage("<#7FFFF0>/crx test <chat message>      <#A0AEC0>Simulate incoming chat game", false);
        hud.sendClientMessage("<#7FFFF0>/crx solve <equation|word>    <#A0AEC0>Directly solve text locally", false);
        hud.sendClientMessage("<#7FFFF0>/crx theme <#hex>              <#A0AEC0>Customize primary color", false);
        hud.sendClientMessage("<" + color + "><b>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</b>", false);
    }

    private static void showStatus() {
        CrxHudRenderer hud = CrxHudRenderer.getInstance();
        CrxConfig cfg = ConfigManager.getConfig();
        String color = cfg.getPrimaryColor();
        long nextSec = CrxGamesClient.getInstance().getPredictor().getSecondsRemaining();

        String delayDisplay;
        if (cfg.isUseCustomDelay()) {
            long ms = Math.max(0L, Math.round(cfg.getCustomDelaySeconds() * 1000.0));
            delayDisplay = cfg.getCustomDelaySeconds() + "s (" + ms + "ms Exact)";
        } else {
            long ms = TierDelayManager.getDefaultDelayForTier(cfg.getTier());
            delayDisplay = cfg.getTier() + " (" + ms + "ms Exact)";
        }

        hud.sendClientMessage("<" + color + "><b>━━━━━━━━ CrxGames Status ━━━━━━━━</b>", false);
        hud.sendClientMessage("<#FFFFFF>Status:     " + (cfg.isPanicMode() ? "<#FFD166>Paused" : "<#5EE29A>Active (Running)"), false);
        hud.sendClientMessage("<#FFFFFF>Mode:       <#5EE29A>100% Offline / Local (No Backend)", false);
        hud.sendClientMessage("<#FFFFFF>Delay:      <#7FFFF0>" + delayDisplay, false);
        hud.sendClientMessage("<#FFFFFF>Next round: <#7FFFF0>~" + nextSec + "s", false);
        hud.sendClientMessage("<" + color + "><b>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</b>", false);
    }
}
