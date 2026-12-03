package com.mrkronick.auracamp.util;

import com.mrkronick.auracamp.AuraCamp;
import com.mrkronick.auracamp.platform.Platform;
import com.mrkronick.auracamp.text.Text;
import org.bukkit.command.ConsoleCommandSender;

import java.util.ArrayList;
import java.util.List;

public final class Banner {

    private static final String AUTHOR = "MrKronick";
    private static final String SITE = "github.com/MrKronick/AuraCamp";

    private static final String[] ART = {
            "    _                          ____",
            "   / \\    _   _  _ __   __ _  / ___|  __ _  _ __ ___   _ __",
            "  / _ \\  | | | || '__| / _` || |     / _` || '_ ` _ \\ | '_ \\",
            " / ___ \\ | |_| || |   | (_| || |___ | (_| || | | | | || |_) |",
            "/_/   \\_\\ \\__,_||_|    \\__,_| \\____| \\__,_||_| |_| |_|| .__/",
            "                                                      |_|"
    };

    private static final String[] PALETTE = {
            "#FFE29A", "#FFC46B", "#FFA24D", "#FF8040", "#FF5E62", "#E8457A", "#C23B8E"
    };

    private Banner() {
    }

    public static void printStart(AuraCamp plugin, List<String> steps, long startedAtNanos) {
        if (!plugin.getConfigManager().settings().banner) {
            return;
        }
        long millis = (System.nanoTime() - startedAtNanos) / 1_000_000L;
        Platform platform = plugin.getPlatform();
        ConsoleCommandSender console = plugin.getServer().getConsoleSender();

        List<String> lines = new ArrayList<>();
        lines.add("");
        for (int i = 0; i < ART.length; i++) {
            lines.add("  <gradient:" + PALETTE[i] + ":" + PALETTE[i + 1] + ">" + Text.escape(ART[i]) + "</gradient>");
        }
        lines.add("");
        lines.add("  <gold><bold>AuraCamp</bold></gold> <white>v" + Text.escape(version(plugin)) + "</white>"
                + "  <dark_gray>by</dark_gray> <aqua>" + AUTHOR + "</aqua>");
        lines.add("  <dark_gray>" + "-".repeat(46) + "</dark_gray>");
        for (String step : steps) {
            lines.add("  <dark_gray>[</dark_gray><green>+</green><dark_gray>]</dark_gray> <gray>" + Text.escape(step) + "</gray>");
        }
        lines.add("  <dark_gray>" + "-".repeat(46) + "</dark_gray>");
        lines.add(row("Server", plugin.getServer().getName() + " " + minecraftVersion(plugin)));
        lines.add(row("Adapter", platform.name()));
        lines.add(row("Language", plugin.getConfigManager().settings().language));
        lines.add(row("Camps", platform.isFolia()
                ? "loaded together with their chunks"
                : plugin.getCampManager().getLoadedCount() + " loaded"));
        lines.add(row("Source", SITE));
        lines.add("");
        lines.add("  <green><bold>Ready</bold></green> <gray>in</gray> <white>" + millis + " ms</white>");
        lines.add("");

        for (String line : lines) {
            platform.sendMessage(console, Text.toLegacy(line));
        }
    }

    public static void printStop(AuraCamp plugin) {
        if (plugin.getConfigManager() == null || !plugin.getConfigManager().settings().banner) {
            return;
        }
        String line = "<gold>[AuraCamp]</gold> <red>Disabled.</red> <gray>See you soon!</gray> <dark_gray>-</dark_gray> <aqua>"
                + AUTHOR + "</aqua>";
        plugin.getPlatform().sendMessage(plugin.getServer().getConsoleSender(), Text.toLegacy(line));
    }

    private static String row(String label, String value) {
        return "  <gray>" + label + "</gray>" + " ".repeat(Math.max(1, 10 - label.length()))
                + "<dark_gray>></dark_gray> <white>" + Text.escape(value) + "</white>";
    }

    private static String version(AuraCamp plugin) {
        try {
            return plugin.getDescription().getVersion();
        } catch (Throwable t) {
            return "?";
        }
    }

    private static String minecraftVersion(AuraCamp plugin) {
        String raw = plugin.getServer().getBukkitVersion();
        int dash = raw.indexOf('-');
        return dash > 0 ? raw.substring(0, dash) : raw;
    }
}
