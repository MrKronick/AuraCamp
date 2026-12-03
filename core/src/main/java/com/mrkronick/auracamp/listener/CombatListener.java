package com.mrkronick.auracamp.listener;

import com.mrkronick.auracamp.AuraCamp;
import com.mrkronick.auracamp.manager.CombatManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

public class CombatListener implements Listener {

    private final AuraCamp plugin;

    public CombatListener(AuraCamp plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Player attacker = CombatManager.resolveAttacker(event.getDamager());
        if (attacker == null || attacker.equals(victim)) {
            return;
        }
        CombatManager combat = plugin.getCombatManager();
        combat.tag(victim.getUniqueId());
        combat.tag(attacker.getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.getCombatManager().untag(event.getEntity().getUniqueId());
    }
}
