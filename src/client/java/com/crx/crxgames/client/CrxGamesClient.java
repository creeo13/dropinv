package com.crx.crxgames.client;

import com.crx.crxgames.client.command.CrxCommand;
import com.crx.crxgames.client.hud.CrxHudRenderer;
import com.crx.crxgames.core.classifier.ChatGameClassifier;
import com.crx.crxgames.core.config.CrxConfig;
import com.crx.crxgames.core.config.ConfigManager;
import com.crx.crxgames.core.model.DetectedGame;
import com.crx.crxgames.core.predict.RollingCooldownPredictor;
import com.crx.crxgames.core.solver.LocalSolver;
import com.crx.crxgames.core.timing.TierDelayManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Environment(EnvType.CLIENT)
public class CrxGamesClient implements ClientModInitializer {
    public static final String MOD_ID = "crxgames";
    public static final Logger LOGGER = LoggerFactory.getLogger("crxgames");
    private static CrxGamesClient INSTANCE;

    private final ChatGameClassifier classifier = new ChatGameClassifier();
    private final TierDelayManager delayManager = new TierDelayManager();
    private final RollingCooldownPredictor predictor = new RollingCooldownPredictor();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2, r -> {
        Thread t = new Thread(r, "CrxGames-Worker");
        t.setDaemon(true);
        return t;
    });

    private String lastSentAnswer = "";
    private long lastSentAnswerTime = 0L;
    private String lastGameSignature = "";
    private long lastGameSolvedTime = 0L;

    @Override
    public void onInitializeClient() {
        INSTANCE = this;
        LOGGER.info("[CrxGames] Initializing CrxGames v1.4.1 by creeo13...");

        ConfigManager.init();
        LocalSolver.getInstance(); // Preload wordlist and anagram dictionary

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> CrxCommand.register(dispatcher));

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            String text = message.getString();
            this.handleIncomingChat(text);
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                String text = message.getString();
                this.handleIncomingChat(text);
            }
        });

        this.scheduler.scheduleAtFixedRate(this::tickRadar, 1L, 1L, TimeUnit.SECONDS);

        LOGGER.info("[CrxGames] CrxGames v1.4.1 initialized successfully! (Standalone offline solver)");
    }

    public static CrxGamesClient getInstance() {
        return INSTANCE;
    }

    public ChatGameClassifier getClassifier() {
        return this.classifier;
    }

    public RollingCooldownPredictor getPredictor() {
        return this.predictor;
    }

    private void handleIncomingChat(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return;
        }

        // CRITICAL RECURSION GUARD: Ignore any messages originating from this mod or commands!
        if (rawText.contains("[CrxGames]") || rawText.contains("CrxGames") || rawText.contains("[crx]")) {
            return;
        }

        // Ignore our own recently sent chat answers so we don't trigger on server chat echoes
        if (this.lastSentAnswer != null && !this.lastSentAnswer.isEmpty()) {
            String stripped = ChatGameClassifier.stripFormatting(rawText).trim();
            if (stripped.equalsIgnoreCase(this.lastSentAnswer) && System.currentTimeMillis() - this.lastSentAnswerTime < 4000L) {
                return;
            }
        }

        Optional<DetectedGame> detected = this.classifier.processChatLine(rawText);
        if (detected.isPresent()) {
            DetectedGame game = detected.get();
            String sig = game.getType() + "|" + game.getPromptLine() + "|" + game.getPlayLine();
            long now = System.currentTimeMillis();
            // Deduplicate identical round broadcasts (e.g. if delivered on both CHAT and GAME)
            if (sig.equals(this.lastGameSignature) && (now - this.lastGameSolvedTime) < 2000L) {
                return;
            }
            this.lastGameSignature = sig;
            this.lastGameSolvedTime = now;
            this.onGameDetected(game);
        }
    }

    private void onGameDetected(DetectedGame game) {
        this.predictor.recordGameHeader(game.getDetectedAtMs());
        CrxConfig config = ConfigManager.getConfig();

        if (!config.isEnabled() || config.isPanicMode()) {
            LOGGER.info("[CrxGames] Game detected but mod is paused or in panic mode.");
            return;
        }

        if (!config.isGameTypeEnabled(game.getType().getConfigKey())) {
            LOGGER.info("[CrxGames] Game type '{}' is disabled in configuration.", game.getType().getConfigKey());
            return;
        }

        LOGGER.info("[CrxGames] Solving game {} locally (Prompt: '{}', Play: '{}')", game.getType(), game.getPromptLine(), game.getPlayLine());
        String answer = LocalSolver.getInstance().solve(game);

        if (answer != null && !answer.trim().isEmpty()) {
            this.lastSentAnswer = answer;
            this.lastSentAnswerTime = System.currentTimeMillis();

            long delayMs = this.delayManager.calculateDelayMs(
                    config.isUseCustomDelay(),
                    config.getCustomDelaySeconds(),
                    config.getTier()
            );

            if (delayMs <= 0L) {
                // Deliver immediately at 0ms delay with zero scheduler overhead
                this.sendMinecraftChatMessage(answer);
                LOGGER.info("[CrxGames] Solved: '{}'. Sent immediately (0ms delay)", answer);
            } else {
                this.scheduler.schedule(() -> this.sendMinecraftChatMessage(answer), delayMs, TimeUnit.MILLISECONDS);
                LOGGER.info("[CrxGames] Solved: '{}'. Scheduled exact answer in {}ms", answer, delayMs);
            }

            CrxHudRenderer.getInstance().sendClientMessage(
                    CrxHudRenderer.getPrefix() + "<#5EE29A>Detected <#7FFFF0>" + game.getType() +
                            "<#5EE29A> -> Answering <#FFFFFF>\"" + answer + "\" <#5EE29A>in " + delayMs + "ms",
                    false
            );
        } else {
            LOGGER.warn("[CrxGames] Unable to solve game of type {}", game.getType());
        }
    }

    private void sendMinecraftChatMessage(String message) {
        try {
            CrxConfig config = ConfigManager.getConfig();
            if (!config.isEnabled() || config.isPanicMode()) {
                return;
            }
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.player != null && client.player.connection != null) {
                Runnable sendTask = () -> {
                    if (client.player != null && client.player.connection != null) {
                        this.lastSentAnswer = message;
                        this.lastSentAnswerTime = System.currentTimeMillis();
                        client.player.connection.sendChat(message);
                        this.delayManager.recordChatMessageSent();
                        LOGGER.info("[CrxGames] Sent chat answer: '{}'", message);
                    }
                };
                if (client.isSameThread()) {
                    sendTask.run();
                } else {
                    client.execute(sendTask);
                }
            }
        } catch (Exception e) {
            LOGGER.error("[CrxGames] Failed to send chat message: {}", e.getMessage());
        }
    }

    private void tickRadar() {
        CrxConfig config = ConfigManager.getConfig();
        if (config.isPredictiveRadar() && !config.isPanicMode() && this.predictor.shouldTriggerWarning(config.getWarningThresholdSeconds())) {
            long remaining = this.predictor.getSecondsRemaining();
            CrxHudRenderer.getInstance().renderWarning(remaining);
        }
    }
}
