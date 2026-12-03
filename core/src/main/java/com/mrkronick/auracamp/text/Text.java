package com.mrkronick.auracamp.text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Text {

    public static final char SECTION = '\u00A7';

    private static final int BOLD = 1;
    private static final int ITALIC = 2;
    private static final int UNDERLINED = 4;
    private static final int STRIKETHROUGH = 8;
    private static final int OBFUSCATED = 16;

    private static final int KIND_COLOR = 0;
    private static final int KIND_GRADIENT = 1;
    private static final int KIND_DECORATION = 2;

    private static final String[] COLOR_NAMES = {
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray",
            "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"};
    private static final int[] COLOR_RGB = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
    private static final char[] COLOR_CODES = "0123456789abcdef".toCharArray();

    private static final Pattern AMP = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Pattern STRIP =
            Pattern.compile("\u00A7x(?:\u00A7[0-9a-fA-F]){6}|\u00A7[0-9a-fk-orA-FK-OR]");

    private Text() {
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("<", "\\<");
    }

    public static String legacyAmpToTags(String raw) {
        Matcher m = AMP.matcher(raw);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(ampTag(Character.toLowerCase(m.group(1).charAt(0)))));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static String strip(String legacy) {
        return legacy == null ? "" : STRIP.matcher(legacy).replaceAll("");
    }

    public static String toLegacy(String template) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        List<Cell> cells = new ArrayList<>(template.length());
        List<Frame> stack = new ArrayList<>();
        int n = template.length();
        int i = 0;
        while (i < n) {
            char c = template.charAt(i);
            if (c == '\\' && i + 1 < n && (template.charAt(i + 1) == '<' || template.charAt(i + 1) == '\\')) {
                append(cells, stack, template.charAt(i + 1));
                i += 2;
                continue;
            }
            if (c == '<') {
                int end = template.indexOf('>', i + 1);
                if (end > i + 1 && applyTag(template.substring(i + 1, end), stack)) {
                    i = end + 1;
                    continue;
                }
            }
            append(cells, stack, c);
            i++;
        }
        return render(cells);
    }

    private static final class Gradient {
        final int[] colors;
        int total;

        Gradient(int[] colors) {
            this.colors = colors;
        }
    }

    private static final class Frame {
        final String name;
        final int kind;
        final int rgb;
        final Gradient gradient;
        final int mask;

        Frame(String name, int kind, int rgb, Gradient gradient, int mask) {
            this.name = name;
            this.kind = kind;
            this.rgb = rgb;
            this.gradient = gradient;
            this.mask = mask;
        }
    }

    private static final class Cell {
        final char ch;
        final int color;
        final int deco;
        final Gradient gradient;
        final int index;

        Cell(char ch, int color, int deco, Gradient gradient, int index) {
            this.ch = ch;
            this.color = color;
            this.deco = deco;
            this.gradient = gradient;
            this.index = index;
        }
    }

    private static void append(List<Cell> cells, List<Frame> stack, char ch) {
        int color = -1;
        Gradient gradient = null;
        int deco = 0;
        for (Frame f : stack) {
            switch (f.kind) {
                case KIND_COLOR -> color = f.rgb;
                case KIND_GRADIENT -> {
                    color = -1;
                    gradient = f.gradient;
                }
                default -> deco |= f.mask;
            }
        }
        int index = gradient != null ? gradient.total++ : 0;
        cells.add(new Cell(ch, color, deco, gradient, index));
    }

    private static boolean applyTag(String rawTag, List<Frame> stack) {
        String tag = rawTag.trim().toLowerCase(Locale.ROOT);
        if (tag.isEmpty()) {
            return false;
        }

        if (tag.charAt(0) == '/') {
            String name = canonical(tag.substring(1).trim());
            for (int k = stack.size() - 1; k >= 0; k--) {
                if (stack.get(k).name.equals(name)) {
                    while (stack.size() > k) {
                        stack.remove(stack.size() - 1);
                    }
                    return true;
                }
            }
            return false;
        }
        if (tag.equals("reset")) {
            stack.clear();
            return true;
        }

        String[] parts = tag.split(":");
        String name = canonical(parts[0]);

        int mask = decorationMask(name);
        if (mask != 0 && parts.length == 1) {
            stack.add(new Frame(name, KIND_DECORATION, 0, null, mask));
            return true;
        }
        if (name.equals("color") || name.equals("colour") || name.equals("c")) {
            if (parts.length < 2) {
                return false;
            }
            int rgb = parseColor(parts[1]);
            if (rgb < 0) {
                return false;
            }
            stack.add(new Frame("color", KIND_COLOR, rgb, null, 0));
            return true;
        }
        if (name.equals("gradient")) {
            List<Integer> colors = new ArrayList<>();
            for (int k = 1; k < parts.length; k++) {
                int rgb = parseColor(parts[k]);
                if (rgb >= 0) {
                    colors.add(rgb);
                }
            }
            if (colors.isEmpty()) {
                return false;
            }
            int[] arr = new int[colors.size()];
            for (int k = 0; k < arr.length; k++) {
                arr[k] = colors.get(k);
            }
            stack.add(new Frame("gradient", KIND_GRADIENT, 0, new Gradient(arr), 0));
            return true;
        }
        if (parts.length == 1) {
            int rgb = parseColor(parts[0]);
            if (rgb >= 0) {
                stack.add(new Frame(parts[0], KIND_COLOR, rgb, null, 0));
                return true;
            }
        }
        return false;
    }

    private static String canonical(String name) {
        return switch (name) {
            case "b" -> "bold";
            case "i", "em" -> "italic";
            case "u", "underline" -> "underlined";
            case "st" -> "strikethrough";
            case "obf" -> "obfuscated";
            default -> name;
        };
    }

    private static int decorationMask(String name) {
        return switch (name) {
            case "bold" -> BOLD;
            case "italic" -> ITALIC;
            case "underlined" -> UNDERLINED;
            case "strikethrough" -> STRIKETHROUGH;
            case "obfuscated" -> OBFUSCATED;
            default -> 0;
        };
    }

    private static int parseColor(String s) {
        if (s.startsWith("#")) {
            if (s.length() != 7) {
                return -1;
            }
            try {
                return Integer.parseInt(s.substring(1), 16);
            } catch (NumberFormatException e) {
                return -1;
            }
        }
        for (int k = 0; k < COLOR_NAMES.length; k++) {
            if (COLOR_NAMES[k].equals(s)) {
                return COLOR_RGB[k];
            }
        }
        return switch (s) {
            case "grey" -> 0xAAAAAA;
            case "dark_grey" -> 0x555555;
            default -> -1;
        };
    }

    private static String ampTag(char code) {
        int digit = Character.digit(code, 16);
        if (digit >= 0) {
            return "<" + COLOR_NAMES[digit] + ">";
        }
        return switch (code) {
            case 'k' -> "<obfuscated>";
            case 'l' -> "<bold>";
            case 'm' -> "<strikethrough>";
            case 'n' -> "<underlined>";
            case 'o' -> "<italic>";
            default -> "<reset>";
        };
    }

    private static String render(List<Cell> cells) {
        StringBuilder out = new StringBuilder(cells.size() + 16);
        int prevColor = -1;
        int prevDeco = 0;
        for (Cell cell : cells) {
            int color = cell.color;
            if (color < 0 && cell.gradient != null) {
                color = gradientColor(cell.gradient, cell.index);
            }
            if (color != prevColor || cell.deco != prevDeco) {
                if (color >= 0) {

                    appendColor(out, color);
                } else if (prevColor != -1 || prevDeco != 0) {
                    out.append(SECTION).append('r');
                }
                if ((cell.deco & BOLD) != 0) out.append(SECTION).append('l');
                if ((cell.deco & ITALIC) != 0) out.append(SECTION).append('o');
                if ((cell.deco & UNDERLINED) != 0) out.append(SECTION).append('n');
                if ((cell.deco & STRIKETHROUGH) != 0) out.append(SECTION).append('m');
                if ((cell.deco & OBFUSCATED) != 0) out.append(SECTION).append('k');
                prevColor = color;
                prevDeco = cell.deco;
            }
            out.append(cell.ch);
        }
        return out.toString();
    }

    private static int gradientColor(Gradient g, int index) {
        int[] cs = g.colors;
        if (cs.length == 1 || g.total <= 1) {
            return cs[0];
        }
        double pos = (double) index / (g.total - 1) * (cs.length - 1);
        int seg = Math.min((int) pos, cs.length - 2);
        double t = pos - seg;
        return lerp(cs[seg], cs[seg + 1], t);
    }

    private static int lerp(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int g = (int) Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int bl = (int) Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static void appendColor(StringBuilder out, int rgb) {
        for (int k = 0; k < COLOR_RGB.length; k++) {
            if (COLOR_RGB[k] == rgb) {
                out.append(SECTION).append(COLOR_CODES[k]);
                return;
            }
        }
        out.append(SECTION).append('x');
        String hex = String.format("%06x", rgb & 0xFFFFFF);
        for (int k = 0; k < hex.length(); k++) {
            out.append(SECTION).append(hex.charAt(k));
        }
    }
}
