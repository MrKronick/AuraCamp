package com.mrkronick.auracamp.util;

import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Compat {

    private static final Object MISSING = new Object();
    private static final Map<String, Object> CACHE = new ConcurrentHashMap<>();

    private Compat() {
    }

    private static <T> T constant(Class<T> type, String... names) {
        for (String name : names) {
            Object value = CACHE.computeIfAbsent(type.getName() + "#" + name, key -> {
                try {
                    Object v = type.getField(name).get(null);
                    return type.isInstance(v) ? v : MISSING;
                } catch (ReflectiveOperationException | LinkageError e) {
                    return MISSING;
                }
            });
            if (value != MISSING) {
                return type.cast(value);
            }
        }
        return null;
    }

    public static Particle particle(String... names) {
        return constant(Particle.class, names);
    }

    public static void playSound(Player player, float volume, float pitch, String... names) {
        Sound sound = constant(Sound.class, names);
        if (sound != null) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
    }

    public static PotionEffectType effect(String key) {
        Object cached = CACHE.computeIfAbsent("effect#" + key, k -> {
            try {
                PotionEffectType type = PotionEffectType.getByKey(NamespacedKey.minecraft(key));
                return type != null ? type : MISSING;
            } catch (RuntimeException | LinkageError e) {
                return MISSING;
            }
        });
        return cached == MISSING ? null : (PotionEffectType) cached;
    }

    @SuppressWarnings("deprecation")
    public static double maxHealth(Player player) {
        try {
            return player.getMaxHealth();
        } catch (Throwable t) {
            return 20.0;
        }
    }
}
