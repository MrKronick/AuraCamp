package com.mrkronick.auracamp.listener;

import com.mrkronick.auracamp.AuraCamp;
import com.mrkronick.auracamp.config.ConfigManager.Settings;
import com.mrkronick.auracamp.config.LocaleManager;
import com.mrkronick.auracamp.gui.CampGUI;
import com.mrkronick.auracamp.gui.CampMenuHolder;
import com.mrkronick.auracamp.manager.CampManager;
import com.mrkronick.auracamp.model.BlockKey;
import com.mrkronick.auracamp.model.CampfireData;
import com.mrkronick.auracamp.util.PlatformScheduler;
import com.mrkronick.auracamp.text.Text;
import com.mrkronick.auracamp.util.Compat;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public class CampListener implements Listener {

    private static final long CLICK_DELAY_MS = 150L;

    private record ShopEntry(String nameKey,
                             Predicate<CampfireData> owned,
                             Consumer<CampfireData> unlock,
                             Predicate<CampfireData> active,
                             BiConsumer<CampfireData, Boolean> setActive,
                             ToIntFunction<Settings> cost) {
    }

    private final AuraCamp plugin;
    private final NamespacedKey waypointKey;
    private final Map<UUID, Long> clickCooldown = new ConcurrentHashMap<>();
    private final Map<UUID, Long> shieldHitCooldown = new ConcurrentHashMap<>();
    private final Map<UUID, Long> compassCooldown = new ConcurrentHashMap<>();
    private final Map<Integer, ShopEntry> shopEntries = new HashMap<>();

    public CampListener(AuraCamp plugin) {
        this.plugin = plugin;
        this.waypointKey = new NamespacedKey(plugin, "camp_waypoint");

        shopEntries.put(CampGUI.SHOP_REGEN, new ShopEntry("shop-items.regen-name",
                CampfireData::hasRegen, d -> {
            d.setHasRegen(true);
            d.setRegenActive(true);
        }, CampfireData::isRegenActive, CampfireData::setRegenActive, s -> s.regenCost));

        shopEntries.put(CampGUI.SHOP_FIRERES, new ShopEntry("shop-items.fireres-name",
                CampfireData::hasFireRes, d -> {
            d.setHasFireRes(true);
            d.setFireResActive(true);
        }, CampfireData::isFireResActive, CampfireData::setFireResActive, s -> s.fireResCost));

        shopEntries.put(CampGUI.SHOP_MOBPROT, new ShopEntry("shop-items.mobprot-name",
                CampfireData::hasMobProt, d -> {
            d.setHasMobProt(true);
            d.setMobProtActive(true);
        }, CampfireData::isMobProtActive, CampfireData::setMobProtActive, s -> s.mobProtCost));

        shopEntries.put(CampGUI.SHOP_FULLPROT, new ShopEntry("shop-items.fullprot-name",
                CampfireData::hasFullProt, d -> {
            d.setHasFullProt(true);
            d.setFullProtActive(true);
        }, CampfireData::isFullProtActive, CampfireData::setFullProtActive, s -> s.fullProtCost));
    }

    private CampManager cm() {
        return plugin.getCampManager();
    }

    private LocaleManager lm() {
        return plugin.getLocaleManager();
    }

    private Settings cfg() {
        return plugin.getConfigManager().settings();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (!CampManager.isCampfireType(block.getType())) {
            return;
        }

        cm().removeCamp(BlockKey.of(block));

        Player player = event.getPlayer();
        if (!player.hasPermission("auracamp.create")) {
            return;
        }
        Settings s = cfg();
        if (!cm().isAdmin(player)) {
            if (cm().countInChunk(block.getWorld().getUID(), block.getX() >> 4, block.getZ() >> 4)
                    >= s.maxCampsPerChunk) {
                lm().send(player, "camp-limit-chunk", "max", String.valueOf(s.maxCampsPerChunk));
                return;
            }
            if (cm().countOwned(player.getUniqueId()) >= s.maxCampsPerPlayer) {
                lm().send(player, "camp-limit-player", "max", String.valueOf(s.maxCampsPerPlayer));
                return;
            }
        }
        cm().createCamp(block, player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        cm().removeCamp(BlockKey.of(event.getBlock()));
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        cm().registerChunk(event.getChunk());
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        cm().unregisterChunk(event.getWorld().getUID(), event.getChunk().getX(), event.getChunk().getZ());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        cm().startPlayerTask(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        cm().handleQuit(id);
        clickCooldown.remove(id);
        shieldHitCooldown.remove(id);
        compassCooldown.remove(id);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        CampfireData data = clicked == null ? null : cm().getOrLoadCamp(clicked);

        if (data == null) {
            if (event.useItemInHand() != Event.Result.DENY) {
                tryUseWaypointCompass(event, player);
            }
            return;
        }
        if (event.useInteractedBlock() == Event.Result.DENY) {
            return;
        }

        if (!cm().canAccess(player, data)) {
            handleOutsider(event, player, data);
            return;
        }

        if (player.isSneaking()) {
            event.setCancelled(true);
            CampGUI.openMain(plugin, player, data);
        }
    }

    private void handleOutsider(PlayerInteractEvent event, Player player, CampfireData data) {
        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (data.isShieldActive()) {
            event.setCancelled(true);
            Settings s = cfg();
            if (s.allowExtinguishEnemyCamp && isExtinguisher(inHand.getType())) {
                long now = System.currentTimeMillis();
                Long last = shieldHitCooldown.get(player.getUniqueId());
                if (last == null || now - last >= s.shieldHitCooldownMillis) {
                    shieldHitCooldown.put(player.getUniqueId(), now);
                    cm().hitShield(player, data);
                }
            }
            return;
        }
        if (player.isSneaking() && inHand.getType().isAir()) {
            lm().send(player, "team.no-access");
        }
    }

    private static boolean isExtinguisher(Material type) {
        return type == Material.WATER_BUCKET || type.name().endsWith("_SHOVEL");
    }

    private void tryUseWaypointCompass(PlayerInteractEvent event, Player player) {
        ItemStack hand = event.getItem();
        if (hand == null || hand.getType() != Material.COMPASS || !hand.hasItemMeta()
                || !(hand.getItemMeta() instanceof CompassMeta meta)) {
            return;
        }
        String idRaw = meta.getPersistentDataContainer().get(waypointKey, PersistentDataType.STRING);
        if (idRaw == null || player.isSneaking()) {
            return;
        }
        event.setCancelled(true);

        UUID campId;
        try {
            campId = UUID.fromString(idRaw);
        } catch (IllegalArgumentException e) {
            lm().send(player, "compass-invalid");
            return;
        }
        Location target = meta.getLodestone();
        if (target == null || target.getWorld() == null) {
            lm().send(player, "compass-invalid");
            return;
        }
        startWaypointTeleport(player, campId, target);
    }

    private void startWaypointTeleport(Player player, UUID campId, Location target) {
        Settings s = cfg();
        UUID id = player.getUniqueId();

        if (s.disableTeleportInCombat && plugin.getCombatManager().isInCombat(id)) {
            lm().sendAlert(player, "teleport-blocked-combat");
            return;
        }
        long now = System.currentTimeMillis();
        Long until = compassCooldown.get(id);
        if (until != null && until > now) {
            long seconds = (until - now + 999L) / 1000L;
            lm().sendActionBar(player, "teleport-cooldown", "seconds", String.valueOf(seconds));
            return;
        }
        compassCooldown.put(id, now + s.compassCooldownSeconds * 1000L);

        PlatformScheduler.loadChunkThen(target, () -> {
            Block campBlock = target.getBlock();
            CampfireData data = cm().getOrLoadCamp(campBlock);
            if (data == null || !data.getCampId().equals(campId) || !cm().canAccess(player, data)) {
                failTeleport(player, "compass-invalid");
                return;
            }
            Location dest = findSafeDestination(campBlock);
            if (dest == null) {
                failTeleport(player, "teleport-unsafe");
                return;
            }
            PlatformScheduler.runForEntity(plugin, player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                if (s.disableTeleportInCombat && plugin.getCombatManager().isInCombat(id)) {
                    compassCooldown.remove(id);
                    lm().sendAlert(player, "teleport-blocked-combat");
                    return;
                }
                Location from = player.getLocation();
                dest.setYaw(from.getYaw());
                dest.setPitch(from.getPitch());
                PlatformScheduler.teleport(player, dest, ok -> {
                    if (ok) {
                        PlatformScheduler.runForEntity(plugin, player, () ->
                                Compat.playSound(player, 1.0f, 1.0f, "ENTITY_ENDERMAN_TELEPORT"));
                    }
                });
            });
        }, () -> failTeleport(player, "compass-invalid"));
    }

    private void failTeleport(Player player, String messageKey) {
        compassCooldown.remove(player.getUniqueId());
        PlatformScheduler.runForEntity(plugin, player, () -> lm().send(player, messageKey));
    }

    private Location findSafeDestination(Block campBlock) {
        for (int dy = 1; dy <= 3; dy++) {
            Block feet = campBlock.getRelative(0, dy, 0);
            Block head = campBlock.getRelative(0, dy + 1, 0);
            if (feet.isPassable() && !feet.isLiquid() && head.isPassable() && !head.isLiquid()) {
                return new Location(campBlock.getWorld(), campBlock.getX() + 0.5, campBlock.getY() + dy,
                        campBlock.getZ() + 0.5);
            }
        }
        return null;
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof CampMenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof CampMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() != top || (!event.isLeftClick() && !event.isRightClick())) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = clickCooldown.put(player.getUniqueId(), now);
        if (last != null && now - last < CLICK_DELAY_MS) {
            return;
        }

        CampfireData data = cm().getCamp(holder.getKey());
        if (data == null) {
            player.closeInventory();
            return;
        }
        if (!isNear(player, data)) {
            player.closeInventory();
            lm().send(player, "gui-too-far");
            return;
        }
        if (!cm().canAccess(player, data)) {
            player.closeInventory();
            lm().send(player, "team.no-access");
            return;
        }

        int slot = event.getRawSlot();
        if (holder.getType() == CampMenuHolder.Type.MAIN) {
            handleMainClick(player, data, holder, slot);
        } else {
            handleShopClick(player, data, holder, slot);
        }
    }

    private boolean isNear(Player player, CampfireData data) {
        Location pl = player.getLocation();
        if (pl.getWorld() == null || !pl.getWorld().getUID().equals(data.getKey().world())) {
            return false;
        }
        double max = cfg().guiMaxDistance;
        double dx = pl.getX() - (data.getKey().x() + 0.5);
        double dy = pl.getY() - (data.getKey().y() + 0.5);
        double dz = pl.getZ() - (data.getKey().z() + 0.5);
        return dx * dx + dy * dy + dz * dz <= max * max;
    }

    private void handleMainClick(Player player, CampfireData data, CampMenuHolder holder, int slot) {
        switch (slot) {
            case CampGUI.SLOT_UPGRADE_OR_SHOP -> {
                if (!requireManage(player, data)) {
                    return;
                }
                if (data.getLevel() < 3) {
                    upgrade(player, data);
                } else {
                    PlatformScheduler.runForEntity(plugin, player, () -> CampGUI.openShop(plugin, player, data));
                }
            }
            case CampGUI.SLOT_SHIELD -> {
                if (!requireManage(player, data)) {
                    return;
                }
                data.setShieldEnabled(!data.isShieldEnabled());
                cm().saveCampData(data);
                lm().send(player, data.isShieldEnabled() ? "shield-toggled-on" : "shield-toggled-off");
                Compat.playSound(player, 0.7f, 1.0f, "UI_BUTTON_CLICK");
                CampGUI.refresh(plugin, holder, data);
            }
            case CampGUI.SLOT_COMPASS -> {
                if (data.getLevel() >= 3) {
                    bindCompass(player, data);
                }
            }
            default -> {
            }
        }
    }

    private boolean requireManage(Player player, CampfireData data) {
        if (cm().canManage(player, data)) {
            return true;
        }
        lm().send(player, "team.not-owner");
        return false;
    }

    private void upgrade(Player player, CampfireData data) {
        int next = data.getLevel() + 1;
        var levelSettings = cfg().levels[next];
        Material material = levelSettings.upgradeMaterial();
        int amount = levelSettings.upgradeAmount();

        if (!consumeItems(player, material, amount)) {
            lm().send(player, "not-enough-items", "amount", String.valueOf(amount), "item", CampGUI.pretty(material));
            return;
        }
        data.setLevel(next);
        data.setShieldHealth(cm().getMaxShield(next));
        cm().saveCampData(data);

        if (next == 3) {
            lm().send(player, "camp-max-unlocked");
        } else {
            lm().send(player, "camp-upgraded", "level", String.valueOf(next));
        }
        Compat.playSound(player, 0.8f, 1.0f, "BLOCK_ANVIL_USE");

        PlatformScheduler.runForEntity(plugin, player, () -> CampGUI.openMain(plugin, player, data));
    }

    private void bindCompass(Player player, CampfireData data) {
        PlayerInventory inv = player.getInventory();
        ItemStack hand = inv.getItemInMainHand();
        if (hand.getType() != Material.COMPASS || !(hand.getItemMeta() instanceof CompassMeta)) {
            lm().send(player, "compass-need-compass");
            return;
        }
        Location loc = data.getLocation();
        if (loc == null) {
            return;
        }
        ItemStack one = hand.clone();
        one.setAmount(1);
        CompassMeta meta = (CompassMeta) one.getItemMeta();
        meta.setLodestone(loc);
        meta.setLodestoneTracked(false);
        meta.getPersistentDataContainer().set(waypointKey, PersistentDataType.STRING, data.getCampId().toString());
        one.setItemMeta(meta);

        if (hand.getAmount() > 1) {

            hand.setAmount(hand.getAmount() - 1);
            inv.setItemInMainHand(hand);
            for (ItemStack leftover : inv.addItem(one).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
        } else {
            inv.setItemInMainHand(one);
        }
        lm().send(player, "compass-bound");
        Compat.playSound(player, 1.0f, 1.0f, "ENTITY_EXPERIENCE_ORB_PICKUP");
        player.closeInventory();
    }

    private void handleShopClick(Player player, CampfireData data, CampMenuHolder holder, int slot) {
        if (data.getLevel() < 3) {
            player.closeInventory();
            return;
        }
        if (!requireManage(player, data)) {
            return;
        }
        if (slot == CampGUI.SHOP_BACK) {
            PlatformScheduler.runForEntity(plugin, player, () -> CampGUI.openMain(plugin, player, data));
            return;
        }

        Settings s = cfg();
        ShopEntry entry = shopEntries.get(slot);
        if (entry != null) {
            if (entry.owned().test(data)) {
                entry.setActive().accept(data, !entry.active().test(data));
            } else {
                String name = plainName(entry.nameKey());
                if (!tryBuy(player, s, entry.cost().applyAsInt(s), name)) {
                    return;
                }
                entry.unlock().accept(data);
            }
            cm().saveCampData(data);
            CampGUI.refresh(plugin, holder, data);
            return;
        }

        if (slot == CampGUI.SHOP_RADIUS && data.getRadiusTier() < 3) {
            int next = data.getRadiusTier() + 1;
            if (tryBuy(player, s, s.radiusTiers[next].cost(), "Radius " + (int) s.radiusTiers[next].radius())) {
                data.setRadiusTier(next);
                cm().saveCampData(data);
                CampGUI.refresh(plugin, holder, data);
            }
        } else if (slot == CampGUI.SHOP_MEMBERS && data.getMemberTier() < 2) {
            int next = data.getMemberTier() + 1;
            if (tryBuy(player, s, s.memberTiers[next].cost(), "Members " + s.memberTiers[next].maxMembers())) {
                data.setMemberTier(next);
                cm().saveCampData(data);
                CampGUI.refresh(plugin, holder, data);
            }
        }
    }

    private String plainName(String nameKey) {
        return Text.strip(lm().text(nameKey));
    }

    private boolean tryBuy(Player player, Settings s, int cost, String itemName) {
        if (!consumeItems(player, s.currency, cost)) {
            lm().send(player, "not-enough-items", "amount", String.valueOf(cost), "item", CampGUI.pretty(s.currency));
            return false;
        }
        lm().send(player, "shop-purchased", "item", itemName);
        Compat.playSound(player, 0.8f, 1.2f, "ENTITY_PLAYER_LEVELUP");
        return true;
    }

    private boolean consumeItems(Player player, Material material, int amount) {
        if (amount <= 0) {
            return false;
        }
        PlayerInventory inv = player.getInventory();
        int have = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inv.getItem(i);
            if (isPlain(stack, material)) {
                have += stack.getAmount();
            }
        }
        if (have < amount) {
            return false;
        }
        int remaining = amount;
        for (int i = 0; i < 36 && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!isPlain(stack, material)) {
                continue;
            }
            int take = Math.min(remaining, stack.getAmount());
            if (take == stack.getAmount()) {
                inv.setItem(i, null);
            } else {
                stack.setAmount(stack.getAmount() - take);
                inv.setItem(i, stack);
            }
            remaining -= take;
        }
        return true;
    }

    private static boolean isPlain(ItemStack stack, Material material) {
        return stack != null && stack.getType() == material && !stack.hasItemMeta();
    }
}
