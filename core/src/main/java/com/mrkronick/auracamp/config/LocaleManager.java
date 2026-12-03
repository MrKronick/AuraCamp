package com.mrkronick.auracamp.config;

import com.mrkronick.auracamp.AuraCamp;
import com.mrkronick.auracamp.config.ConfigManager.MessageOutput;
import com.mrkronick.auracamp.text.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class LocaleManager {

    private static final Pattern LANG = Pattern.compile("^[a-z]{2}_[A-Z]{2}$");
    private static final String FALLBACK_LANG = "en_US";

    private final AuraCamp plugin;
    private volatile FileConfiguration locale;

    public LocaleManager(AuraCamp plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        String lang = plugin.getConfigManager().settings().language;
        File file = new File(plugin.getDataFolder(), "locales/" + lang + ".yml");
        boolean valid = lang != null && LANG.matcher(lang).matches()
                && (file.exists() || plugin.getResource("locales/" + lang + ".yml") != null);
        if (!valid) {
            plugin.getLogger().warning("Unknown language '" + lang + "', falling back to " + FALLBACK_LANG);
            lang = FALLBACK_LANG;
            file = new File(plugin.getDataFolder(), "locales/" + lang + ".yml");
        }

        if (!file.exists()) {
            File parent = file.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            if (plugin.getResource("locales/" + lang + ".yml") != null) {
                plugin.saveResource("locales/" + lang + ".yml", false);
            }
        }

        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);

        YamlConfiguration defaults = loadJarLocale(lang);
        if (defaults == null) {
            defaults = loadJarLocale(FALLBACK_LANG);
        }
        if (defaults != null) {
            cfg.setDefaults(defaults);
        }
        this.locale = cfg;
    }

    private YamlConfiguration loadJarLocale(String lang) {
        try (InputStream in = plugin.getResource("locales/" + lang + ".yml")) {
            if (in == null) {
                return null;
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return YamlConfiguration.loadConfiguration(reader);
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Cannot read bundled locale " + lang + ": " + e.getMessage());
            return null;
        }
    }

    public String raw(String path) {
        String value = locale.getString(path);
        return value != null ? value : "<red>Missing message: " + path + "</red>";
    }

    public String text(String path, String... placeholders) {
        return build(raw(path), placeholders);
    }

    public List<String> lines(String path, String... placeholders) {
        List<String> source = locale.getStringList(path);
        List<String> result = new ArrayList<>(source.size());
        for (String line : source) {
            result.add(build(line, placeholders));
        }
        return result;
    }

    private String build(String rawText, String... placeholders) {
        String template = Text.legacyAmpToTags(rawText);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            template = template.replace("%" + placeholders[i] + "%", Text.escape(placeholders[i + 1]));
        }
        return Text.toLegacy(template);
    }

    public void send(CommandSender sender, String path, String... placeholders) {
        plugin.getPlatform().sendMessage(sender, text(path, placeholders));
    }

    public void sendAlert(Player player, String path, String... placeholders) {
        String msg = text(path, placeholders);
        MessageOutput mode = plugin.getConfigManager().settings().messageOutput;
        if (mode == MessageOutput.CHAT || mode == MessageOutput.BOTH) {
            plugin.getPlatform().sendMessage(player, msg);
        }
        if (mode == MessageOutput.ACTIONBAR || mode == MessageOutput.BOTH) {
            plugin.getPlatform().sendActionBar(player, msg);
        }
    }

    public void sendActionBar(Player player, String path, String... placeholders) {
        plugin.getPlatform().sendActionBar(player, text(path, placeholders));
    }
}
