package com.mrkronick.auracamp.config;

import com.mrkronick.auracamp.AuraCamp;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.potion.PotionEffectType;

import java.util.Locale;
import java.util.logging.Logger;

public class ConfigManager {

    public enum MessageOutput { CHAT, ACTIONBAR, BOTH }

    public record LevelSettings(double radius, double healAmount, long healIntervalSeconds, int maxMembers,
                                PotionEffectType effect, int effectAmplifier,
                                Material upgradeMaterial, int upgradeAmount, int shieldHp) {
    }

    public record RadiusTier(int cost, double radius) {
    }

    public record MemberTier(int cost, int maxMembers) {
    }

    private final AuraCamp plugin;
    private volatile Settings settings;

    public ConfigManager(AuraCamp plugin) {
        this.plugin = plugin;
        plugin.saveDefaultConfig();
        this.settings = new Settings(plugin.getConfig(), plugin.getLogger());
    }

    public Settings settings() {
        return settings;
    }

    public void reload() {
        plugin.reloadConfig();
        this.settings = new Settings(plugin.getConfig(), plugin.getLogger());
    }

    public static final class Settings {
        public final String language;
        public final boolean banner;
        public final MessageOutput messageOutput;

        public final int combatTagSeconds;
        public final boolean disableHealingInCombat;
        public final boolean disableTeleportInCombat;
        public final boolean allowExtinguishEnemyCamp;

        public final LevelSettings[] levels = new LevelSettings[4];

        public final Material currency;
        public final int regenCost;
        public final int regenAmplifier;
        public final int fireResCost;
        public final int fireResAmplifier;
        public final int mobProtCost;
        public final int fullProtCost;

        public final RadiusTier[] radiusTiers = new RadiusTier[4];

        public final MemberTier[] memberTiers = new MemberTier[3];

        public final int maxCampsPerPlayer;
        public final int maxCampsPerChunk;
        public final int compassCooldownSeconds;
        public final int inviteExpireSeconds;
        public final int guiMaxDistance;
        public final int shieldRegenSeconds;
        public final long shieldHitCooldownMillis;
        public final boolean membersCanManage;

        Settings(FileConfiguration c, Logger log) {
            language = c.getString("language", "en_US");
            banner = c.getBoolean("startup-banner", true);
            messageOutput = parseOutput(c.getString("message-output", "BOTH"), log);

            combatTagSeconds = intIn(c, log, "pvp.combat-tag-seconds", 15, 0, 600);
            disableHealingInCombat = c.getBoolean("pvp.disable-healing-in-combat", true);
            disableTeleportInCombat = c.getBoolean("pvp.disable-teleport-in-combat", true);
            allowExtinguishEnemyCamp = c.getBoolean("pvp.allow-extinguish-enemy-camp", true);

            double[] defRadius = {0, 6.0, 12.0, 18.0};
            double[] defHeal = {0, 1.0, 1.5, 2.0};
            int[] defInterval = {0, 4, 3, 2};
            int[] defMembers = {0, 3, 5, 8};
            String[] defEffect = {"", "REGENERATION", "REGENERATION", ""};
            int[] defAmp = {0, 0, 1, 0};
            int[] defShield = {0, 0, 3, 5};
            Material[] defMat = {null, null, Material.COPPER_INGOT, Material.AMETHYST_SHARD};
            int[] defAmount = {0, 0, 16, 16};

            for (int lvl = 1; lvl <= 3; lvl++) {
                String p = "levels." + lvl + ".";
                Material upMat = null;
                int upAmount = 0;
                if (lvl >= 2) {
                    upMat = material(c, log, p + "upgrade-cost.material", defMat[lvl]);
                    upAmount = intIn(c, log, p + "upgrade-cost.amount", defAmount[lvl], 1, 2304);
                }
                levels[lvl] = new LevelSettings(
                        dblIn(c, log, p + "radius", defRadius[lvl], 1.0, 256.0),
                        dblIn(c, log, p + "heal-amount", defHeal[lvl], 0.0, 40.0),
                        intIn(c, log, p + "heal-interval-seconds", defInterval[lvl], 1, 3600),
                        intIn(c, log, p + "max-members", defMembers[lvl], 1, 64),
                        effect(c, log, p + "effect", defEffect[lvl]),
                        intIn(c, log, p + "effect-amplifier", defAmp[lvl], 0, 10),
                        upMat,
                        upAmount,
                        intIn(c, log, p + "shield-hp", defShield[lvl], 0, 100));
            }

            currency = material(c, log, "shop.currency", Material.DIAMOND);
            regenCost = intIn(c, log, "shop.effects.regeneration.cost", 5, 1, 2304);
            regenAmplifier = intIn(c, log, "shop.effects.regeneration.amplifier", 0, 0, 10);
            fireResCost = intIn(c, log, "shop.effects.fire-resistance.cost", 8, 1, 2304);
            fireResAmplifier = intIn(c, log, "shop.effects.fire-resistance.amplifier", 0, 0, 10);
            mobProtCost = intIn(c, log, "shop.protections.mob-protection.cost", 25, 1, 2304);
            fullProtCost = intIn(c, log, "shop.protections.full-protection.cost", 64, 1, 2304);

            int[] defRadCost = {0, 16, 32, 64};
            double[] defRad = {0, 24.0, 42.0, 100.0};
            for (int t = 1; t <= 3; t++) {
                String p = "shop.radius-upgrades.tier-" + t + ".";
                radiusTiers[t] = new RadiusTier(
                        intIn(c, log, p + "cost", defRadCost[t], 1, 2304),
                        dblIn(c, log, p + "radius", defRad[t], 1.0, 256.0));
            }

            int[] defMemCost = {0, 50, 100};
            int[] defMem = {0, 12, 16};
            for (int t = 1; t <= 2; t++) {
                String p = "shop.member-upgrades.tier-" + t + ".";
                memberTiers[t] = new MemberTier(
                        intIn(c, log, p + "cost", defMemCost[t], 1, 2304),
                        intIn(c, log, p + "max-members", defMem[t], 1, 64));
            }

            maxCampsPerPlayer = intIn(c, log, "limits.max-camps-per-player", 5, 1, 1000);
            maxCampsPerChunk = intIn(c, log, "limits.max-camps-per-chunk", 2, 1, 256);
            compassCooldownSeconds = intIn(c, log, "compass.cooldown-seconds", 30, 0, 3600);
            inviteExpireSeconds = intIn(c, log, "team.invite-expire-seconds", 60, 5, 3600);
            membersCanManage = c.getBoolean("team.members-can-manage", false);
            guiMaxDistance = intIn(c, log, "gui.max-distance", 10, 2, 64);
            shieldRegenSeconds = intIn(c, log, "shield.regen-seconds", 60, 0, 86400);
            shieldHitCooldownMillis = intIn(c, log, "shield.hit-cooldown-ms", 500, 0, 10000);
        }
    }

    private static MessageOutput parseOutput(String raw, Logger log) {
        try {
            return MessageOutput.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            log.warning("config.yml: message-output must be CHAT, ACTIONBAR or BOTH (got '" + raw + "'), using BOTH");
            return MessageOutput.BOTH;
        }
    }

    private static int intIn(FileConfiguration c, Logger log, String path, int def, int min, int max) {
        int v = c.getInt(path, def);
        if (v < min || v > max) {
            int fixed = Math.max(min, Math.min(max, v));
            log.warning("config.yml: " + path + " = " + v + " is out of range [" + min + ", " + max + "], using " + fixed);
            return fixed;
        }
        return v;
    }

    private static double dblIn(FileConfiguration c, Logger log, String path, double def, double min, double max) {
        double v = c.getDouble(path, def);
        if (Double.isNaN(v) || v < min || v > max) {
            double fixed = Double.isNaN(v) ? def : Math.max(min, Math.min(max, v));
            log.warning("config.yml: " + path + " = " + v + " is out of range [" + min + ", " + max + "], using " + fixed);
            return fixed;
        }
        return v;
    }

    private static Material material(FileConfiguration c, Logger log, String path, Material def) {
        String name = c.getString(path);
        if (name == null || name.isBlank()) {
            return def;
        }
        Material m = Material.matchMaterial(name.trim());
        if (m == null || !m.isItem() || m.isAir()) {
            log.warning("config.yml: " + path + " = '" + name + "' is not a valid item, using " + def);
            return def;
        }
        return m;
    }

    private static PotionEffectType effect(FileConfiguration c, Logger log, String path, String def) {
        String name = c.getString(path, def);
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            PotionEffectType type = PotionEffectType.getByKey(
                    NamespacedKey.minecraft(name.trim().toLowerCase(Locale.ROOT)));
            if (type != null) {
                return type;
            }
        } catch (IllegalArgumentException ignored) {

        }
        log.warning("config.yml: " + path + " = '" + name + "' is not a valid potion effect, effect disabled");
        return null;
    }
}
