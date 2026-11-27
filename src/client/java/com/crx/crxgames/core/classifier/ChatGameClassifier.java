package com.crx.crxgames.core.classifier;

import com.crx.crxgames.core.model.ChatGameType;
import com.crx.crxgames.core.model.DetectedGame;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatGameClassifier {
    private static final Pattern HEADER_PATTERN = Pattern.compile("(?i)^[^a-zA-Z0-9]*(?:CHAT\\s*GAMES?|CHATREACTION)[^a-zA-Z0-9]*$");
    private static final Pattern SINGLE_LINE_PATTERN = Pattern.compile("(?i)^(?:\\[(?:CHAT\\s*GAMES?|CHATREACTION)\\]|(?:CHAT\\s*GAMES?|CHATREACTION):)\\s*(.*)$");
    private static final Pattern WINNER_PATTERN = Pattern.compile("(?i)(?:\\bin\\s+[0-9.]+\\s+seconds\\b|nobody\\s+(?:solved|guessed|typed|unscrambled|unreversed|answered)|no\\s+one\\s+(?:solved|guessed|typed|unscrambled|unreversed|answered)|time'?s\\s+up)");
    private static final Pattern SINGLE_LINE_SPLIT_PATTERN = Pattern.compile("(?i)^((?:unscramble|scramble|anagram|reverse|unreverse|solve|calculate|math|trivia|quiz|fill(?:\\s+in)?\\s+the\\s+(?:gaps?|blanks?)|type(?:\\s+(?:the\\s+)?(?:word|letters|phrase|text|code|following|this))?|guess\\s+the\\s+number)(?:\\s+(?:the\\s+)?(?:word|words|letters|equation|math|problem|phrase|text|question))?)[:\\s]+(.*)$");

    private static final Pattern UNSCRAMBLE_PATTERN = Pattern.compile("(?i)(unscramble|scramble|anagram)");
    private static final Pattern FILL_GAPS_PATTERN = Pattern.compile("(?i)(fill\\s+(in\\s+)?the\\s+gaps?|missing\\s+letters?|fill\\s+the\\s+blanks?)");
    private static final Pattern REVERSE_PATTERN = Pattern.compile("(?i)(unreverse|reverse|backwards|reversed)");
    private static final Pattern TRIVIA_PATTERN = Pattern.compile("(?i)(trivia|answer\\s+(?:the\\s+)?question|quiz|first\\s+to\\s+answer)");
    private static final Pattern MATH_PATTERN = Pattern.compile("(?i)(?:solve|equation|math|calculate|(?:\\(\\s*)*[-+]?\\s*\\d+(?:\\.\\d+)?(?:\\s*\\))*\\s*[+\\-*/xX\u00d7\u00f7^%]\\s*(?:\\(\\s*)*[-+]?\\s*\\d+)");
    private static final Pattern TYPE_LITERAL_PATTERN = Pattern.compile("(?i)(type\\s+(?:the\\s+)?(?:letters|words?|phrase|text|code|string|following|this)|typing\\s+speed|first\\s+to\\s+type|fastest\\s+to\\s+type)");
    private static final Pattern GUESS_NUMBER_PATTERN = Pattern.compile("(?i)guess\\s+the\\s+number");

    private boolean armed = false;
    private String lastPromptLine = "";
    private long armedTimestamp = 0L;

    private static final Pattern COLOR_CODE_PATTERN = Pattern.compile("\u00a7[0-9a-fA-Fk-orK-ORxX]");
    private static final Pattern PUA_PATTERN = Pattern.compile("[\\uE000-\\uF8FF]");

    public static String stripFormatting(String input) {
        if (input == null) {
            return "";
        }
        String cleaned = COLOR_CODE_PATTERN.matcher(input).replaceAll("");
        cleaned = PUA_PATTERN.matcher(cleaned).replaceAll("");
        return cleaned.trim();
    }

    public synchronized Optional<DetectedGame> processChatLine(String rawMessage) {
        if (rawMessage == null) {
            return Optional.empty();
        }
        String message = stripFormatting(rawMessage);
        if (message.isEmpty()) {
            return Optional.empty();
        }

        // CRITICAL GUARD: Absolutely NEVER process our own mod messages or command outputs!
        if (message.contains("[CrxGames]") || message.contains("CrxGames") || message.contains("[crx]")) {
            return Optional.empty();
        }

        // Single-line format (e.g. "[ChatGames] Solve: -4 + 10" or "ChatGames: Unscramble amindod")
        Matcher singleMatcher = SINGLE_LINE_PATTERN.matcher(message);
        if (singleMatcher.find()) {
            String content = singleMatcher.group(1).trim();
            if (WINNER_PATTERN.matcher(content).find()) {
                return Optional.empty();
            }
            String promptPart = "";
            String playPart = content;
            int colonIdx = content.indexOf(':');
            if (colonIdx > 0 && colonIdx < content.length() - 1) {
                promptPart = content.substring(0, colonIdx).trim();
                playPart = content.substring(colonIdx + 1).trim();
            } else {
                Matcher splitM = SINGLE_LINE_SPLIT_PATTERN.matcher(content);
                if (splitM.matches()) {
                    promptPart = splitM.group(1).trim();
                    playPart = splitM.group(2).trim();
                }
            }
            ChatGameType type = classifyGame(promptPart, playPart);
            if (type != ChatGameType.UNKNOWN) {
                String roundId = "rnd_" + UUID.randomUUID().toString().substring(0, 8);
                return Optional.of(new DetectedGame(type, promptPart, playPart, System.currentTimeMillis(), roundId));
            }
        }

        // Multi-line header detection (e.g. "---------------- CHATGAMES ----------------")
        if (HEADER_PATTERN.matcher(message).matches() || message.matches("(?i)^[-=_*~]{4,}\\s*(?:CHAT\\s*GAMES?|CHATREACTION)\\s*[-=_*~]{4,}$")) {
            this.armed = true;
            this.lastPromptLine = "";
            this.armedTimestamp = System.currentTimeMillis();
            return Optional.empty();
        }

        // Reset if armed for more than 4 seconds without challenge line
        if (this.armed && System.currentTimeMillis() - this.armedTimestamp > 4000L) {
            this.armed = false;
            this.lastPromptLine = "";
        }

        if (this.armed) {
            // Disarm immediately if this CHATGAMES block is just a winner/timeout announcement
            if (WINNER_PATTERN.matcher(message).find()) {
                this.armed = false;
                this.lastPromptLine = "";
                return Optional.empty();
            }

            if (message.startsWith("\u25b6") || message.startsWith(">") || message.startsWith("->")) {
                // Only strip the bullet prefix (▶, ->, or >) and trailing spaces; preserve any leading '-' (like '-4 + 10')!
                String playLine = message.replaceFirst("^(?:\u25b6|->|>)\\s*", "").trim();
                ChatGameType type = classifyGame(this.lastPromptLine, playLine);
                String roundId = "rnd_" + UUID.randomUUID().toString().substring(0, 8);
                DetectedGame game = new DetectedGame(type, this.lastPromptLine, playLine, System.currentTimeMillis(), roundId);
                this.armed = false;
                this.lastPromptLine = "";
                return Optional.of(game);
            }
            this.lastPromptLine = message;
        }

        return Optional.empty();
    }

    public static ChatGameType classifyGame(String promptLine, String playLine) {
        String prompt = promptLine != null ? promptLine : "";
        String play = playLine != null ? playLine : "";
        String combined = (prompt + " " + play).toLowerCase();

        if (GUESS_NUMBER_PATTERN.matcher(combined).find()) {
            return ChatGameType.GUESS_THE_NUMBER;
        }
        if (FILL_GAPS_PATTERN.matcher(combined).find()) {
            return ChatGameType.FILL_GAPS;
        }
        if (TYPE_LITERAL_PATTERN.matcher(combined).find()) {
            return ChatGameType.TYPE_LITERAL;
        }
        if (UNSCRAMBLE_PATTERN.matcher(combined).find()) {
            return ChatGameType.UNSCRAMBLE;
        }
        if (REVERSE_PATTERN.matcher(combined).find()) {
            return ChatGameType.REVERSE;
        }
        if (play.matches(".*(?:[a-zA-Z]_[a-zA-Z_]|_[a-zA-Z]).*")) {
            return ChatGameType.FILL_GAPS;
        }
        if (MATH_PATTERN.matcher(combined).find()) {
            return ChatGameType.MATH;
        }
        if (TRIVIA_PATTERN.matcher(combined).find()) {
            return ChatGameType.TRIVIA;
        }
        return ChatGameType.UNKNOWN;
    }

    public boolean isArmed() {
        return this.armed;
    }

    public void reset() {
        this.armed = false;
        this.lastPromptLine = "";
    }
}
