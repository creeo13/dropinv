package com.crx.crxgames.core.model;

public enum ChatGameType {
    UNSCRAMBLE("unscramble"),
    FILL_GAPS("fillGaps"),
    REVERSE("reverse"),
    TRIVIA("trivia"),
    MATH("math"),
    TYPE_LITERAL("typeLiteral"),
    GUESS_THE_NUMBER("guessTheNumber"),
    UNKNOWN("unknown");

    private final String configKey;

    ChatGameType(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigKey() {
        return this.configKey;
    }
}
