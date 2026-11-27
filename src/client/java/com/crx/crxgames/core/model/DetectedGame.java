package com.crx.crxgames.core.model;

public class DetectedGame {
    private final ChatGameType type;
    private final String promptLine;
    private final String playLine;
    private final long detectedAtMs;
    private final String roundId;

    public DetectedGame(ChatGameType type, String promptLine, String playLine, long detectedAtMs, String roundId) {
        this.type = type;
        this.promptLine = promptLine != null ? promptLine : "";
        this.playLine = playLine != null ? playLine : "";
        this.detectedAtMs = detectedAtMs;
        this.roundId = roundId != null ? roundId : "";
    }

    public ChatGameType getType() {
        return this.type;
    }

    public String getPromptLine() {
        return this.promptLine;
    }

    public String getPlayLine() {
        return this.playLine;
    }

    public long getDetectedAtMs() {
        return this.detectedAtMs;
    }

    public String getRoundId() {
        return this.roundId;
    }
}
