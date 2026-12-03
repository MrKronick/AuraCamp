package com.mrkronick.auracamp.manager;

import com.mrkronick.auracamp.AuraCamp;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CombatManager {

    private final AuraCamp plugin;
    private final Map<UUID, Long> tags = new ConcurrentHashMap<>();

    public CombatManager(AuraCamp plugin) {
        this.plugin = plugin;
    }

    public void tag(UUID playerId) {
        int seconds = plugin.getConfigManager().settings().combatTagSeconds;
        if (seconds <= 0) {
            return;
        }
        tags.put(playerId, System.currentTimeMillis() + seconds * 1000L);
    }

    public boolean isInCombat(UUID playerId) {
        Long expire = tags.get(playerId);
        if (expire == null) {
            return false;
        }
        if (System.currentTimeMillis() > expire) {
            tags.remove(playerId, expire);
            return false;
        }
        return true;
    }

    public void untag(UUID playerId) {
        tags.remove(playerId);
    }

    public void cleanup() {
        long now = System.currentTimeMillis();
        tags.values().removeIf(expire -> expire < now);
    }

    public static Player resolveAttacker(Entity damager) {
        if (damager instanceof Player p) {
            return p;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }
}
