package com.crx.crxgames.core.solver;

import com.crx.crxgames.core.model.ChatGameType;
import com.crx.crxgames.core.model.DetectedGame;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LocalSolver {
    private static final LocalSolver INSTANCE = new LocalSolver();

    private static final Pattern MATH_EXPR_PATTERN = Pattern.compile(
            "((?:\\(\\s*)*[-+]?\\s*\\d+(?:\\.\\d+)?(?:\\s*\\))*(?:\\s*[+\\-*/xX\u00d7\u00f7^%]\\s*(?:\\(\\s*)*[-+]?\\s*\\d+(?:\\.\\d+)?(?:\\s*\\))*)+)"
    );

    private final List<String> dictionary = new ArrayList<>();
    private final Set<String> dictionarySet = new HashSet<>();
    private final Map<String, List<String>> anagramMap = new HashMap<>();
    private final Map<String, String> triviaMap = new HashMap<>();

    public static LocalSolver getInstance() {
        return INSTANCE;
    }

    public LocalSolver() {
        this.loadWordlist();
        this.loadTrivia();
    }

    private void loadWordlist() {
        // Load clean standard Minecraft items/words first so they have priority on ties
        String[] commonWords = {
                "Diamond", "Netherite", "Emerald", "Gold", "Iron", "Redstone", "Lapis Lazuli",
                "Copper", "Coal", "Quartz", "Amethyst", "Obsidian", "Bedrock", "Cobblestone",
                "Stone", "Deepslate", "Granite", "Diorite", "Andesite", "Sandstone", "Basalt",
                "Blackstone", "End Stone", "Purpur", "Prismarine", "Sea Lantern", "Glowstone",
                "Netherrack", "Soul Sand", "Soul Soil", "Ancient Debris", "Nether Star",
                "Ender Dragon", "Wither", "Warden", "Elder Guardian", "Iron Golem", "Snow Golem",
                "Creeper", "Zombie", "Skeleton", "Enderman", "Spider", "Cave Spider", "Witch",
                "Slime", "Magma Cube", "Blaze", "Ghast", "Piglin", "Zombified Piglin", "Hoglin",
                "Shulker", "Vindicator", "Evoker", "Pillager", "Ravager", "Vex", "Phantom",
                "Villager", "Wandering Trader", "Allay", "Axolotl", "Bee", "Cat", "Ocelot",
                "Wolf", "Fox", "Horse", "Donkey", "Mule", "Llama", "Camel", "Sniffer", "Armadillo",
                "Cow", "Pig", "Sheep", "Chicken", "Rabbit", "Turtle", "Pufferfish", "Salmon",
                "Cod", "Squid", "Glow Squid", "Dolphin", "Polar Bear", "Panda", "Bat", "Strider",
                "Pickaxe", "Axe", "Shovel", "Hoe", "Sword", "Bow", "Crossbow", "Trident",
                "Mace", "Shield", "Elytra", "Helmet", "Chestplate", "Leggings", "Boots",
                "Golden Apple", "Enchanted Golden Apple", "Golden Carrot", "Ender Pearl",
                "Eye of Ender", "Totem of Undying", "Blaze Rod", "Blaze Powder", "Brewing Stand",
                "Anvil", "Enchanting Table", "Crafting Table", "Furnace", "Blast Furnace",
                "Smoker", "Beacon", "Conduit", "Respawn Anchor", "Lodestone", "Crafter",
                "Fire Charge", "Smithing Template", "Music Disc", "Cyan Banner", "Ender Chest",
                "Diamond Sword", "Diamond Pickaxe", "Netherite Sword", "Netherite Ingot"
        };
        for (String w : commonWords) {
            this.addDictionaryWord(w);
        }

        try (InputStream is = getClass().getResourceAsStream("/assets/crxgames/wordlist.txt")) {
            if (is != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        String word = line.trim();
                        if (!word.isEmpty()) {
                            this.addDictionaryWord(word);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void addDictionaryWord(String word) {
        if (dictionarySet.add(word.toLowerCase())) {
            dictionary.add(word);
        }
        String key = sortLetters(word);
        if (!key.isEmpty()) {
            anagramMap.computeIfAbsent(key, k -> new ArrayList<>()).add(word);
        }
    }

    private static String sortLetters(String input) {
        if (input == null) return "";
        char[] chars = input.toLowerCase().replaceAll("[^a-z0-9]", "").toCharArray();
        Arrays.sort(chars);
        return new String(chars);
    }

    private void loadTrivia() {
        triviaMap.put("who created minecraft", "Notch");
        triviaMap.put("who made minecraft", "Notch");
        triviaMap.put("creator of minecraft", "Notch");
        triviaMap.put("who developed minecraft", "Mojang");
        triviaMap.put("who owns minecraft", "Microsoft");
        triviaMap.put("what year was minecraft", "2009");
        triviaMap.put("highest build height", "320");
        triviaMap.put("max build height", "320");
        triviaMap.put("build limit", "320");
        triviaMap.put("lowest build height", "-64");
        triviaMap.put("lowest y level", "-64");
        triviaMap.put("lowest y coordinate", "-64");
        triviaMap.put("strongest armor", "Netherite");
        triviaMap.put("strongest tool", "Netherite");
        triviaMap.put("strongest material", "Netherite");
        triviaMap.put("eyes of ender for end portal", "12");
        triviaMap.put("eyes of ender needed", "12");
        triviaMap.put("eyes of ender", "12");
        triviaMap.put("obsidian for nether portal", "10");
        triviaMap.put("minimum obsidian for nether portal", "10");
        triviaMap.put("how many obsidian for a nether portal", "10");
        triviaMap.put("mob that explodes", "Creeper");
        triviaMap.put("which mob explodes", "Creeper");
        triviaMap.put("what mob explodes", "Creeper");
        triviaMap.put("mob drops ender pearl", "Enderman");
        triviaMap.put("drops ender pearl", "Enderman");
        triviaMap.put("mob drops blaze rod", "Blaze");
        triviaMap.put("mob drops gunpowder", "Creeper");
        triviaMap.put("mob drops string", "Spider");
        triviaMap.put("mob drops nether star", "Wither");
        triviaMap.put("drops a nether star", "Wither");
        triviaMap.put("drops totem of undying", "Evoker");
        triviaMap.put("item to tame wolf", "Bone");
        triviaMap.put("tame a wolf", "Bone");
        triviaMap.put("item to tame cat", "Raw Cod");
        triviaMap.put("tame a cat", "Raw Cod");
        triviaMap.put("tame a parrot", "Seeds");
        triviaMap.put("breed cows", "Wheat");
        triviaMap.put("breed sheep", "Wheat");
        triviaMap.put("breed pigs", "Carrot");
        triviaMap.put("breed chickens", "Seeds");
        triviaMap.put("most saturation", "Golden Carrot");
        triviaMap.put("best food", "Golden Carrot");
        triviaMap.put("final boss", "Ender Dragon");
        triviaMap.put("dimension ender dragon", "The End");
        triviaMap.put("dimension of the ender dragon", "The End");
        triviaMap.put("where to find ancient debris", "Nether");
        triviaMap.put("ore to craft netherite", "Ancient Debris");
        triviaMap.put("best y level for diamond", "-58");
        triviaMap.put("height of steve", "1.8");
        triviaMap.put("max stack size", "64");
        triviaMap.put("ticks per second", "20");
        triviaMap.put("how many tps", "20");
        triviaMap.put("player hearts", "10");
        triviaMap.put("player health", "20");
        triviaMap.put("max enchant level for sharpness", "5");
        triviaMap.put("max level of sharpness", "5");
        triviaMap.put("max level of protection", "4");
        triviaMap.put("max level of unbreaking", "3");
        triviaMap.put("max level of efficiency", "5");
        triviaMap.put("max level of fortune", "3");
        triviaMap.put("max level of looting", "3");
        triviaMap.put("block cannot be broken in survival", "Bedrock");
        triviaMap.put("unbreakable block", "Bedrock");
        triviaMap.put("currency used by villagers", "Emerald");
        triviaMap.put("villagers trade with", "Emerald");
    }

    public String solve(DetectedGame game) {
        if (game == null) return null;
        ChatGameType type = game.getType();
        String playLine = game.getPlayLine();
        String promptLine = game.getPromptLine();

        return switch (type) {
            case MATH -> solveMath(playLine, promptLine);
            case REVERSE -> solveReverse(playLine, promptLine);
            case TYPE_LITERAL -> solveTypeLiteral(playLine, promptLine);
            case UNSCRAMBLE -> solveUnscramble(playLine, promptLine);
            case FILL_GAPS -> solveFillGaps(playLine, promptLine);
            case GUESS_THE_NUMBER -> solveGuessTheNumber(playLine, promptLine);
            case TRIVIA -> solveTrivia(promptLine, playLine);
            case UNKNOWN -> solveAutoDetect(playLine, promptLine);
        };
    }

    public String solveAutoDetect(String playLine, String promptLine) {
        String mathAns = solveMath(playLine, promptLine);
        if (mathAns != null) return mathAns;

        String fillAns = solveFillGaps(playLine, promptLine);
        if (fillAns != null) return fillAns;

        String unscrambleAns = solveUnscramble(playLine, promptLine);
        if (unscrambleAns != null) return unscrambleAns;

        String triviaAns = solveTrivia(promptLine, playLine);
        if (triviaAns != null) return triviaAns;

        return solveReverse(playLine, promptLine);
    }

    public String solveMath(String playLine, String promptLine) {
        // Check playLine first so numbers in promptLine (like "Round 1:") don't interfere
        String result = extractAndEvaluateMath(playLine);
        if (result != null) return result;

        result = extractAndEvaluateMath(promptLine);
        if (result != null) return result;

        return extractAndEvaluateMath((playLine + " " + promptLine).trim());
    }

    private String extractAndEvaluateMath(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        String normalized = text
                .replace("[", "(")
                .replace("]", ")")
                .replace("{", "(")
                .replace("}", ")")
                .replaceAll("(?i)\\bplus\\b", "+")
                .replaceAll("(?i)\\bminus\\b", "-")
                .replaceAll("(?i)\\bmultiplied\\s+by\\b", "*")
                .replaceAll("(?i)\\btimes\\b", "*")
                .replaceAll("(?i)\\bdivided\\s+by\\b", "/")
                .trim();

        Matcher m = MATH_EXPR_PATTERN.matcher(normalized);
        if (m.find()) {
            String expr = m.group(1).trim();
            Double result = evaluateMath(expr);
            if (result != null && Double.isFinite(result)) {
                return formatMathResult(result);
            }
        }
        return null;
    }

    public String solveReverse(String playLine, String promptLine) {
        String target = playLine != null ? playLine.trim() : "";
        if (target.isEmpty() || target.equalsIgnoreCase("reverse")) {
            Matcher m = Pattern.compile("(?i)reverse(?:\\s+the\\s+(?:word|text))?[:\\s]+[\"']?([^\"'\n\r]+)[\"']?").matcher(promptLine != null ? promptLine : "");
            if (m.find()) {
                target = m.group(1);
            }
        }
        target = target.replaceAll("^[\"']|[\"']$", "").trim();
        if (target.length() < 2) return null;
        return new StringBuilder(target).reverse().toString();
    }

    public String solveTypeLiteral(String playLine, String promptLine) {
        if (playLine != null && !playLine.trim().isEmpty() && !playLine.equalsIgnoreCase("type")) {
            return playLine.replaceAll("^[\"']|[\"']$", "").trim();
        }
        Matcher m = Pattern.compile("(?i)type(?:\\s+the\\s+(?:word|phrase|text|letters|code))?[:\\s]+[\"']?([^\"'\n\r]+)[\"']?").matcher(promptLine != null ? promptLine : "");
        if (m.find()) {
            return m.group(1).trim();
        }
        return null;
    }

    public String solveUnscramble(String playLine, String promptLine) {
        String target = (playLine != null ? playLine : "").replaceAll("^[\"']|[\"']$", "").trim();
        if (target.isEmpty() || target.equalsIgnoreCase("unscramble")) {
            Matcher m = Pattern.compile("(?i)unscramble(?:\\s+the\\s+(?:word|letters))?[:\\s]+[\"']?([a-zA-Z0-9_ -]+)[\"']?").matcher(promptLine != null ? promptLine : "");
            if (m.find()) {
                target = m.group(1).trim();
            }
        }
        if (target.length() < 2) return null;

        String match = lookupAnagram(target);
        if (match != null) return match;

        // Try single words if target contains extra words
        for (String part : target.split("\\s+")) {
            if (part.length() >= 2) {
                String partMatch = lookupAnagram(part);
                if (partMatch != null) return partMatch;
            }
        }
        return null;
    }

    private String lookupAnagram(String scrambled) {
        String key = sortLetters(scrambled);
        List<String> candidates = anagramMap.get(key);
        if (candidates == null || candidates.isEmpty()) return null;
        if (candidates.size() == 1) return candidates.get(0);

        int inputSpaces = countSpaces(scrambled);
        boolean inputHasDigits = scrambled.matches(".*\\d.*");

        for (String candidate : candidates) {
            boolean candHasDigits = candidate.matches(".*\\d.*");
            if (countSpaces(candidate) == inputSpaces && candHasDigits == inputHasDigits) {
                return candidate;
            }
        }
        return candidates.get(0);
    }

    private static int countSpaces(String s) {
        int count = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == ' ') count++;
        }
        return count;
    }

    public String solveFillGaps(String playLine, String promptLine) {
        String target = playLine != null ? playLine.trim() : "";
        if (!containsGapChar(target) && promptLine != null && containsGapChar(promptLine)) {
            target = promptLine.trim();
        }
        if (!containsGapChar(target)) return null;

        // Normalize * or ? to _
        target = target.replace('*', '_').replace('?', '_');

        // Try full phrase match first (supports multi-word like "F_r_ C_ar_e" or single-word like "D_am_nd")
        Matcher phraseM = Pattern.compile("([a-zA-Z0-9_]+(?:\\s+[a-zA-Z0-9_]+)*)").matcher(target);
        while (phraseM.find()) {
            String patternStr = phraseM.group(1).trim();
            if (patternStr.contains("_") && patternStr.length() >= 2) {
                String match = matchGapPattern(patternStr);
                if (match != null) return match;

                // Handle spaced-out letters like "d _ a _ o n d"
                if (patternStr.contains(" ")) {
                    String collapsed = patternStr.replace(" ", "");
                    String collapsedMatch = matchGapPattern(collapsed);
                    if (collapsedMatch != null) return collapsedMatch;
                }
            }
        }
        return null;
    }

    private boolean containsGapChar(String s) {
        return s != null && (s.contains("_") || s.contains("*") || s.contains("?"));
    }

    private String matchGapPattern(String patternStr) {
        StringBuilder regex = new StringBuilder("^");
        for (int i = 0; i < patternStr.length(); i++) {
            char c = patternStr.charAt(i);
            if (c == '_') {
                regex.append("[a-zA-Z0-9]");
            } else if (c == ' ') {
                regex.append("\\s");
            } else {
                regex.append(Pattern.quote(String.valueOf(c)));
            }
        }
        regex.append("$");
        Pattern pat = Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE);
        for (String word : dictionary) {
            if (word.length() == patternStr.length() && pat.matcher(word).matches()) {
                return word;
            }
        }
        return null;
    }

    public String solveTrivia(String promptLine, String playLine) {
        String combined = ((promptLine != null ? promptLine : "") + " " + (playLine != null ? playLine : "")).toLowerCase().trim();
        for (Map.Entry<String, String> entry : triviaMap.entrySet()) {
            if (combined.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    public String solveGuessTheNumber(String playLine, String promptLine) {
        String combined = ((promptLine != null ? promptLine : "") + " " + (playLine != null ? playLine : ""));
        Matcher m = Pattern.compile("(?i)(-?\\d+)\\s*(?:-|to|and)\\s*(-?\\d+)").matcher(combined);
        if (m.find()) {
            try {
                long min = Long.parseLong(m.group(1));
                long max = Long.parseLong(m.group(2));
                return String.valueOf((min + max) / 2);
            } catch (Exception ignored) {
            }
        }
        return "50";
    }

    public static Double evaluateMath(String expression) {
        if (expression == null || expression.trim().isEmpty()) {
            return null;
        }
        final String sanitized = expression
                .replace("×", "*")
                .replace("÷", "/")
                .replace("x", "*")
                .replace("X", "*")
                .replaceAll("[^0-9+\\-*/%^().]", "");
        if (sanitized.isEmpty() || !sanitized.matches(".*[0-9].*")) {
            return null;
        }
        try {
            return new Object() {
                int pos = -1, ch;

                void nextChar() {
                    ch = (++pos < sanitized.length()) ? sanitized.charAt(pos) : -1;
                }

                boolean eat(int charToEat) {
                    while (ch == ' ') nextChar();
                    if (ch == charToEat) {
                        nextChar();
                        return true;
                    }
                    return false;
                }

                double parse() {
                    nextChar();
                    double x = parseExpression();
                    if (pos < sanitized.length()) throw new RuntimeException("Unexpected: " + (char) ch);
                    return x;
                }

                double parseExpression() {
                    double x = parseTerm();
                    for (;;) {
                        if (eat('+')) x += parseTerm();
                        else if (eat('-')) x -= parseTerm();
                        else return x;
                    }
                }

                double parseTerm() {
                    double x = parseFactor();
                    for (;;) {
                        if (eat('*')) x *= parseFactor();
                        else if (eat('/')) {
                            double d = parseFactor();
                            if (d == 0.0) throw new ArithmeticException("Division by zero");
                            x /= d;
                        } else if (eat('%')) {
                            double d = parseFactor();
                            if (d == 0.0) throw new ArithmeticException("Modulo by zero");
                            x %= d;
                        } else return x;
                    }
                }

                double parseFactor() {
                    if (eat('+')) return parseFactor();
                    if (eat('-')) return -parseFactor();

                    double x;
                    int startPos = this.pos;
                    if (eat('(')) {
                        x = parseExpression();
                        if (!eat(')')) throw new RuntimeException("Missing ')'");
                    } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                        while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                        x = Double.parseDouble(sanitized.substring(startPos, this.pos));
                    } else {
                        throw new RuntimeException("Unexpected: " + (char) ch);
                    }

                    if (eat('^')) x = Math.pow(x, parseFactor());
                    return x;
                }
            }.parse();
        } catch (Exception e) {
            return null;
        }
    }

    public static String formatMathResult(double val) {
        if (Math.abs(val) < 1e-9) {
            return "0";
        }
        if (Math.floor(val) == val && !Double.isInfinite(val)) {
            return String.valueOf((long) val);
        }
        return String.format(Locale.US, "%.2f", val).replaceAll("\\.?0+$", "");
    }
}
