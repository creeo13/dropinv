package com.crx.crxgames.client.hud;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MessageFormatter {
    private static final Pattern TAG_PATTERN = Pattern.compile("(?i)<(?:#([0-9a-f]{6})|sh:#([0-9a-f]{6,8})|sh:(off)|([biu])|/(?:[biu])?|/)>");
    private static final Pattern LEGACY_PATTERN = Pattern.compile("\u00a7([0-9a-fk-or])", Pattern.CASE_INSENSITIVE);
    public static final String PREFIX = "<#00FFAA><b>[CrxGames]</b></> ";

    public static Component format(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        String parsedInput = convertLegacyCodes(input);
        MutableComponent root = Component.empty();
        Matcher matcher = TAG_PATTERN.matcher(parsedInput);
        int lastEnd = 0;
        Style currentStyle = Style.EMPTY;
        while (matcher.find()) {
            int start = matcher.start();
            if (start > lastEnd) {
                String textSegment = parsedInput.substring(lastEnd, start);
                root.append(Component.literal(textSegment).withStyle(currentStyle));
            }
            String hexColor = matcher.group(1);
            String formatting = matcher.group(4);
            String matchedTag = matcher.group(0);

            if (hexColor != null) {
                try {
                    int rgb = Integer.parseInt(hexColor, 16);
                    currentStyle = currentStyle.withColor(TextColor.fromRgb(rgb));
                } catch (Exception ignored) {}
            } else if (formatting != null) {
                char f = Character.toLowerCase(formatting.charAt(0));
                if (f == 'b') {
                    currentStyle = currentStyle.withBold(true);
                } else if (f == 'i') {
                    currentStyle = currentStyle.withItalic(true);
                } else if (f == 'u') {
                    currentStyle = currentStyle.withUnderlined(true);
                }
            } else if (matchedTag.equalsIgnoreCase("</>")) {
                currentStyle = Style.EMPTY;
            } else if (matchedTag.equalsIgnoreCase("</b>")) {
                currentStyle = currentStyle.withBold(false);
            } else if (matchedTag.equalsIgnoreCase("</i>")) {
                currentStyle = currentStyle.withItalic(false);
            } else if (matchedTag.equalsIgnoreCase("</u>")) {
                currentStyle = currentStyle.withUnderlined(false);
            }
            lastEnd = matcher.end();
        }
        if (lastEnd < parsedInput.length()) {
            String trailing = parsedInput.substring(lastEnd);
            root.append(Component.literal(trailing).withStyle(currentStyle));
        }
        return root;
    }

    private static String convertLegacyCodes(String text) {
        if (!text.contains("\u00a7")) {
            return text;
        }
        StringBuilder sb = new StringBuilder();
        Matcher m = LEGACY_PATTERN.matcher(text);
        int last = 0;
        while (m.find()) {
            sb.append(text, last, m.start());
            char code = Character.toLowerCase(m.group(1).charAt(0));
            switch (code) {
                case '0' -> sb.append("<#000000>");
                case '1' -> sb.append("<#0000AA>");
                case '2' -> sb.append("<#00AA00>");
                case '3' -> sb.append("<#00AAAA>");
                case '4' -> sb.append("<#AA0000>");
                case '5' -> sb.append("<#AA00AA>");
                case '6' -> sb.append("<#FFAA00>");
                case '7' -> sb.append("<#AAAAAA>");
                case '8' -> sb.append("<#555555>");
                case '9' -> sb.append("<#5555FF>");
                case 'a' -> sb.append("<#55FF55>");
                case 'b' -> sb.append("<#55FFFF>");
                case 'c' -> sb.append("<#FF5555>");
                case 'd' -> sb.append("<#FF55FF>");
                case 'e' -> sb.append("<#FFFF55>");
                case 'f' -> sb.append("<#FFFFFF>");
                case 'l' -> sb.append("<b>");
                case 'o' -> sb.append("<i>");
                case 'n' -> sb.append("<u>");
                case 'r' -> sb.append("</>");
            }
            last = m.end();
        }
        sb.append(text.substring(last));
        return sb.toString();
    }
}
