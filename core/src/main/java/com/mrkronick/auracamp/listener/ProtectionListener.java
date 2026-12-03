package com.mrkronick.auracamp.listener;

import com.mrkronick.auracamp.AuraCamp;
import com.mrkronick.auracamp.manager.CampManager;
import com.mrkronick.auracamp.manager.CombatManager;
import com.mrkronick.auracamp.model.BlockKey;
import com.mrkronick.auracamp.model.CampfireData;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;

public class ProtectionListener implements Listener {

    private final AuraCamp plugin;

    public ProtectionListener(AuraCamp plugin) {
        this.plugin = plugin;
    }

    private CampManager cm() {
        return plugin.getCampManager();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobTarget(EntityTargetLivingEntityEvent event) {
        if (!(event.getEntity() instanceof Enemy) || !(event.getTarget() instanceof Player player)) {
            return;
        }

        EntityTargetEvent.TargetReason reason = event.getReason();
        if (reason == EntityTargetEvent.TargetReason.TARGET_ATTACKED_ENTITY
                || reason == EntityTargetEvent.TargetReason.TARGET_ATTACKED_NEARBY_ENTITY) {
            return;
        }
        if (cm().findProtectingCamp(player, d -> d.hasMobProt() && d.isMobProtActive()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFullImmunity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        CombatManager combat = plugin.getCombatManager();

        if (combat.isInCombat(victim.getUniqueId())) {
            return;
        }
        if (cm().findProtectingCamp(victim, d -> d.hasFullProt() && d.isFullProtActive()) == null) {
            return;
        }
        Player attacker = CombatManager.resolveAttacker(event.getDamager());
        if (attacker != null && !attacker.equals(victim)) {
            combat.tag(attacker.getUniqueId());
        }
        event.setCancelled(true);
    }

    private boolean isShielded(Block block) {
        return CampManager.isCampfireType(block.getType()) && cm().isShieldActive(BlockKey.of(block));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::isShielded);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::isShielded);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (isShielded(event.getToBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (event.getItem().getType() != Material.WATER_BUCKET) {
            return;
        }
        if (!(event.getBlock().getBlockData() instanceof Directional directional)) {
            return;
        }
        if (isShielded(event.getBlock().getRelative(directional.getFacing()))) {
            event.setCancelled(true);
        }
    }

    private static boolean isWaterBottle(PotionMeta meta) {
        Object base = meta.getBasePotionType();
        return base instanceof Keyed keyed && "water".equals(keyed.getKey().getKey());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPotionHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof ThrownPotion potion)) {
            return;
        }
        ItemStack stack = potion.getItem();
        if (!(stack.getItemMeta() instanceof PotionMeta meta) || !isWaterBottle(meta)) {
            return;
        }
        Location at = potion.getLocation();
        World world = at.getWorld();
        if (world == null) {
            return;
        }
        int bx = at.getBlockX();
        int by = at.getBlockY();
        int bz = at.getBlockZ();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (cm().isShieldActive(new BlockKey(world.getUID(), bx + dx, by + dy, bz + dz))) {
                        event.setCancelled(true);
                        potion.remove();
                        return;
                    }
                }
            }
        }
    }
}
