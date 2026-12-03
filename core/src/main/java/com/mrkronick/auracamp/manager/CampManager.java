package com.mrkronick.auracamp.manager;

import com.mrkronick.auracamp.AuraCamp;
import com.mrkronick.auracamp.config.ConfigManager.LevelSettings;
import com.mrkronick.auracamp.config.ConfigManager.Settings;
import com.mrkronick.auracamp.model.BlockKey;
import com.mrkronick.auracamp.model.CampfireData;
import com.mrkronick.auracamp.util.Compat;
import com.mrkronick.auracamp.util.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Campfire;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class CampManager {

    public static final String PERM_ADMIN = "auracamp.admin";

    public record Invite(UUID campId, UUID inviter, long expiresAt) {
    }

    private final AuraCamp plugin;
    private final NamespacedKey campIdKey, ownerKey, levelKey, shieldKey, shieldToggleKey;
    private final NamespacedKey shopFlagsKey, radiusTierKey, memberTierKey, membersKey;

    private final Map<BlockKey, CampfireData> camps = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastHealTime = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastCombatNotice = new ConcurrentHashMap<>();
    private final Map<UUID, Invite> pendingInvites = new ConcurrentHashMap<>();
    private final java.util.Set<UUID> playerTasks = ConcurrentHashMap.newKeySet();

    public CampManager(AuraCamp plugin) {
        this.plugin = plugin;
        this.campIdKey = new NamespacedKey(plugin, "camp_id");
        this.ownerKey = new NamespacedKey(plugin, "camp_owner");
        this.levelKey = new NamespacedKey(plugin, "camp_level");
        this.shieldKey = new NamespacedKey(plugin, "camp_shield");
        this.shieldToggleKey = new NamespacedKey(plugin, "camp_shield_toggle");
        this.shopFlagsKey = new NamespacedKey(plugin, "camp_shop_flags");
        this.radiusTierKey = new NamespacedKey(plugin, "camp_radius_tier");
        this.memberTierKey = new NamespacedKey(plugin, "camp_member_tier");
        this.membersKey = new NamespacedKey(plugin, "camp_members");
    }

    private Settings cfg() {
        return plugin.getConfigManager().settings();
    }

    public static boolean isCampfireType(Material material) {
        return material == Material.CAMPFIRE || material == Material.SOUL_CAMPFIRE;
    }

    public void start() {
        PlatformScheduler.runGlobalTimer(plugin, this::globalTick, 20L, 20L);

        if (!PlatformScheduler.isFolia()) {
            for (World world : Bukkit.getWorlds()) {
                for (Chunk chunk : world.getLoadedChunks()) {
                    registerChunk(chunk);
                }
            }
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            startPlayerTask(player);
        }
    }

    public void registerChunk(Chunk chunk) {

        for (BlockState state : chunk.getTileEntities()) {
            if (!(state instanceof Campfire)) {
                continue;
            }
            Block block = state.getBlock();
            if (camps.containsKey(BlockKey.of(block))) {
                continue;
            }
            CampfireData data = loadFromBlock(block);
            if (data != null) {
                camps.put(data.getKey(), data);
            }
        }
    }

    public void unregisterChunk(UUID worldId, int chunkX, int chunkZ) {
        camps.keySet().removeIf(k -> k.world().equals(worldId) && k.chunkX() == chunkX && k.chunkZ() == chunkZ);
    }

    public CampfireData getCamp(BlockKey key) {
        return camps.get(key);
    }

    public CampfireData getOrLoadCamp(Block block) {
        if (block == null || !isCampfireType(block.getType())) {
            return null;
        }
        BlockKey key = BlockKey.of(block);
        CampfireData cached = camps.get(key);
        if (cached != null) {
            return cached;
        }
        CampfireData loaded = loadFromBlock(block);
        if (loaded != null) {
            CampfireData prev = camps.putIfAbsent(key, loaded);
            return prev != null ? prev : loaded;
        }
        return null;
    }

    public CampfireData findById(UUID campId) {
        for (CampfireData data : camps.values()) {
            if (data.getCampId().equals(campId)) {
                return data;
            }
        }
        return null;
    }

    public CampfireData nearestCamp(Location from, double maxDistance) {
        if (from.getWorld() == null) {
            return null;
        }
        UUID worldId = from.getWorld().getUID();
        CampfireData best = null;
        double bestSq = maxDistance * maxDistance;
        for (CampfireData data : camps.values()) {
            BlockKey k = data.getKey();
            if (!k.world().equals(worldId)) {
                continue;
            }
            double dx = from.getX() - (k.x() + 0.5);
            double dy = from.getY() - (k.y() + 0.5);
            double dz = from.getZ() - (k.z() + 0.5);
            double sq = dx * dx + dy * dy + dz * dz;
            if (sq <= bestSq) {
                bestSq = sq;
                best = data;
            }
        }
        return best;
    }

    public int getLoadedCount() {
        return camps.size();
    }

    public int countOwned(UUID owner) {
        int count = 0;
        for (CampfireData data : camps.values()) {
            if (data.isOwner(owner)) {
                count++;
            }
        }
        return count;
    }

    public int countInChunk(UUID worldId, int chunkX, int chunkZ) {
        int count = 0;
        for (BlockKey k : camps.keySet()) {
            if (k.world().equals(worldId) && k.chunkX() == chunkX && k.chunkZ() == chunkZ) {
                count++;
            }
        }
        return count;
    }

    public void removeCamp(BlockKey key) {
        camps.remove(key);
    }

    public boolean isAdmin(Player player) {
        return player.hasPermission(PERM_ADMIN);
    }

    public boolean canAccess(Player player, CampfireData data) {
        return data.isMember(player.getUniqueId()) || isAdmin(player);
    }

    public boolean canManage(Player player, CampfireData data) {
        return isAdmin(player) || data.isOwner(player.getUniqueId())
                || (cfg().membersCanManage && data.isMember(player.getUniqueId()));
    }

    public CampfireData createCamp(Block block, UUID owner) {
        if (!isCampfireType(block.getType())) {
            return null;
        }
        BlockKey key = BlockKey.of(block);
        CampfireData data = new CampfireData(UUID.randomUUID(), key, owner, 1, getMaxShield(1), true);
        if (block.getBlockData() instanceof org.bukkit.block.data.type.Campfire cf) {
            data.setLit(cf.isLit());
        }
        camps.put(key, data);
        writeToBlock(data, block);
        return data;
    }

    public void saveCampData(CampfireData data) {
        Location loc = data.getLocation();
        if (loc == null) {
            return;
        }
        PlatformScheduler.runAtLocationNowOrLater(plugin, loc, () -> writeToBlock(data, loc.getBlock()));
    }

    private void writeToBlock(CampfireData data, Block block) {
        if (!isCampfireType(block.getType()) || !(block.getState() instanceof Campfire state)) {
            return;
        }
        PersistentDataContainer pdc = state.getPersistentDataContainer();
        pdc.set(campIdKey, PersistentDataType.STRING, data.getCampId().toString());
        if (data.getOwner() != null) {
            pdc.set(ownerKey, PersistentDataType.STRING, data.getOwner().toString());
        }
        pdc.set(levelKey, PersistentDataType.INTEGER, data.getLevel());
        pdc.set(shieldKey, PersistentDataType.INTEGER, data.getShieldHealth());
        pdc.set(shieldToggleKey, PersistentDataType.BYTE, (byte) (data.isShieldEnabled() ? 1 : 0));
        pdc.set(radiusTierKey, PersistentDataType.INTEGER, data.getRadiusTier());
        pdc.set(memberTierKey, PersistentDataType.INTEGER, data.getMemberTier());

        int flags = 0;
        if (data.hasRegen()) flags |= 1;
        if (data.isRegenActive()) flags |= 2;
        if (data.hasFireRes()) flags |= 4;
        if (data.isFireResActive()) flags |= 8;
        if (data.hasMobProt()) flags |= 16;
        if (data.isMobProtActive()) flags |= 32;
        if (data.hasFullProt()) flags |= 64;
        if (data.isFullProtActive()) flags |= 128;
        pdc.set(shopFlagsKey, PersistentDataType.INTEGER, flags);

        String members = data.getMembers().stream().map(UUID::toString).collect(Collectors.joining(","));
        pdc.set(membersKey, PersistentDataType.STRING, members);

        state.update(true, false);
    }

    private CampfireData loadFromBlock(Block block) {
        if (!isCampfireType(block.getType()) || !(block.getState() instanceof Campfire state)) {
            return null;
        }
        PersistentDataContainer pdc = state.getPersistentDataContainer();
        Integer levelRaw = pdc.get(levelKey, PersistentDataType.INTEGER);
        if (levelRaw == null) {
            return null;
        }

        boolean dirty = false;
        UUID campId = parseUuid(pdc.get(campIdKey, PersistentDataType.STRING));
        if (campId == null) {
            campId = UUID.randomUUID();
            dirty = true;
        }
        UUID owner = parseUuid(pdc.get(ownerKey, PersistentDataType.STRING));
        int level = clamp(levelRaw, 1, 3);
        int shield = clamp(pdc.getOrDefault(shieldKey, PersistentDataType.INTEGER, 0), 0, getMaxShield(level));
        boolean shieldEnabled = pdc.getOrDefault(shieldToggleKey, PersistentDataType.BYTE, (byte) 1) == 1;

        CampfireData data = new CampfireData(campId, BlockKey.of(block), owner, level, shield, shieldEnabled);
        data.setRadiusTier(clamp(pdc.getOrDefault(radiusTierKey, PersistentDataType.INTEGER, 0), 0, 3));
        data.setMemberTier(clamp(pdc.getOrDefault(memberTierKey, PersistentDataType.INTEGER, 0), 0, 2));

        int flags = pdc.getOrDefault(shopFlagsKey, PersistentDataType.INTEGER, 0);
        data.setHasRegen((flags & 1) != 0);
        data.setRegenActive((flags & 2) != 0);
        data.setHasFireRes((flags & 4) != 0);
        data.setFireResActive((flags & 8) != 0);
        data.setHasMobProt((flags & 16) != 0);
        data.setMobProtActive((flags & 32) != 0);
        data.setHasFullProt((flags & 64) != 0);
        data.setFullProtActive((flags & 128) != 0);

        String membersRaw = pdc.getOrDefault(membersKey, PersistentDataType.STRING, "");
        if (!membersRaw.isEmpty()) {
            for (String part : membersRaw.split(",")) {
                UUID member = parseUuid(part.trim());
                if (member != null) {
                    data.addMember(member);
                }
            }
        }
        if (block.getBlockData() instanceof org.bukkit.block.data.type.Campfire cf) {
            data.setLit(cf.isLit());
        }
        if (dirty) {
            writeToBlock(data, block);
        }
        return data;
    }

    private static UUID parseUuid(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public double getEffectiveRadius(CampfireData data) {
        Settings s = cfg();
        if (data.getLevel() < 3 || data.getRadiusTier() == 0) {
            return s.levels[data.getLevel()].radius();
        }
        return s.radiusTiers[clamp(data.getRadiusTier(), 1, 3)].radius();
    }

    public int getMaxMembers(CampfireData data) {
        Settings s = cfg();
        if (data.getLevel() < 3 || data.getMemberTier() == 0) {
            return s.levels[data.getLevel()].maxMembers();
        }
        return s.memberTiers[clamp(data.getMemberTier(), 1, 2)].maxMembers();
    }

    public int getMaxShield(int level) {
        return cfg().levels[clamp(level, 1, 3)].shieldHp();
    }

    public boolean isShieldActive(BlockKey key) {
        CampfireData data = camps.get(key);
        return data != null && data.isShieldActive();
    }

    public void hitShield(Player attacker, CampfireData data) {
        data.setShieldHealth(Math.max(0, data.getShieldHealth() - 1));
        data.setShieldTouchedAt(System.currentTimeMillis());
        saveCampData(data);

        Compat.playSound(attacker, 1.0f, 1.0f, "ITEM_SHIELD_BLOCK");
        plugin.getLocaleManager().sendActionBar(attacker, "shield-hit", "hp", String.valueOf(data.getShieldHealth()));

        if (data.getShieldHealth() <= 0) {
            notifyMembers(data, "enemy-extinguished");
        }
    }

    public void notifyMembers(CampfireData data, String path) {
        for (UUID memberId : data.getMembers()) {
            Player member = Bukkit.getPlayer(memberId);
            if (member != null) {
                PlatformScheduler.runForEntity(plugin, member,
                        () -> plugin.getLocaleManager().send(member, path));
            }
        }
    }

    private void regenShield(CampfireData data) {
        int max = getMaxShield(data.getLevel());
        long interval = cfg().shieldRegenSeconds * 1000L;
        if (interval <= 0 || !data.isShieldEnabled() || data.getShieldHealth() >= max) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - data.getShieldTouchedAt() < interval) {
            return;
        }
        data.setShieldHealth(data.getShieldHealth() + 1);
        data.setShieldTouchedAt(now);
        saveCampData(data);
    }

    public void addInvite(UUID target, UUID campId, UUID inviter) {
        long expires = System.currentTimeMillis() + cfg().inviteExpireSeconds * 1000L;
        pendingInvites.put(target, new Invite(campId, inviter, expires));
    }

    public Invite getInvite(UUID target) {
        Invite invite = pendingInvites.get(target);
        if (invite != null && invite.expiresAt() < System.currentTimeMillis()) {
            pendingInvites.remove(target, invite);
            return null;
        }
        return invite;
    }

    public void removeInvite(UUID target) {
        pendingInvites.remove(target);
    }

    public CampfireData findProtectingCamp(Player player, Predicate<CampfireData> feature) {
        Location pl = player.getLocation();
        if (pl.getWorld() == null) {
            return null;
        }
        UUID worldId = pl.getWorld().getUID();
        UUID id = player.getUniqueId();
        for (CampfireData data : camps.values()) {
            if (data.getLevel() >= 3 && data.isLit() && data.getKey().world().equals(worldId)
                    && data.isMember(id) && feature.test(data) && withinRadius(pl, data)) {
                return data;
            }
        }
        return null;
    }

    private boolean withinRadius(Location pl, CampfireData data) {
        double r = getEffectiveRadius(data);
        BlockKey k = data.getKey();
        return Math.abs(pl.getX() - (k.x() + 0.5)) <= r
                && Math.abs(pl.getY() - (k.y() + 0.5)) <= r
                && Math.abs(pl.getZ() - (k.z() + 0.5)) <= r;
    }

    private void globalTick() {
        long now = System.currentTimeMillis();
        pendingInvites.values().removeIf(invite -> invite.expiresAt() < now);
        plugin.getCombatManager().cleanup();

        for (CampfireData data : camps.values()) {
            Location loc = data.getLocation();
            if (loc == null) {
                camps.remove(data.getKey(), data);
                continue;
            }
            PlatformScheduler.runAtLocation(plugin, loc, () -> tickCamp(data));
        }
    }

    private void tickCamp(CampfireData data) {
        BlockKey k = data.getKey();
        World world = Bukkit.getWorld(k.world());
        if (world == null) {
            camps.remove(k, data);
            return;
        }
        if (!world.isChunkLoaded(k.chunkX(), k.chunkZ())) {
            return;
        }
        Block block = world.getBlockAt(k.x(), k.y(), k.z());
        if (!isCampfireType(block.getType())) {
            camps.remove(k, data);
            return;
        }
        boolean lit = block.getBlockData() instanceof org.bukkit.block.data.type.Campfire cf && cf.isLit();
        data.setLit(lit);
        if (!lit) {
            return;
        }
        regenShield(data);
        spawnAuraParticles(block.getLocation(), data.getLevel(), Math.min(getEffectiveRadius(data), 25.0));
    }

    public void startPlayerTask(Player player) {
        UUID id = player.getUniqueId();
        if (!playerTasks.add(id)) {
            return;
        }
        PlatformScheduler.runForEntityTimer(plugin, player, () -> tickPlayer(player),
                () -> playerTasks.remove(id), 20L, 20L);
    }

    public void handleQuit(UUID playerId) {
        playerTasks.remove(playerId);
        lastHealTime.remove(playerId);
        lastCombatNotice.remove(playerId);
        pendingInvites.remove(playerId);
    }

    private void tickPlayer(Player player) {
        if (!player.isOnline() || player.isDead()) {
            return;
        }
        UUID id = player.getUniqueId();
        Location pl = player.getLocation();
        if (pl.getWorld() == null) {
            return;
        }
        UUID worldId = pl.getWorld().getUID();

        List<CampfireData> inRange = null;
        for (CampfireData data : camps.values()) {
            if (!data.isLit() || !data.getKey().world().equals(worldId) || !data.isMember(id)) {
                continue;
            }
            if (withinRadius(pl, data)) {
                if (inRange == null) {
                    inRange = new ArrayList<>(2);
                }
                inRange.add(data);
            }
        }
        if (inRange == null) {
            return;
        }

        Settings s = cfg();
        if (s.disableHealingInCombat && plugin.getCombatManager().isInCombat(id)) {
            long now = System.currentTimeMillis();
            Long last = lastCombatNotice.get(id);
            if (last == null || now - last >= 5000L) {
                lastCombatNotice.put(id, now);
                plugin.getLocaleManager().sendAlert(player, "actionbar-combat");
            }
            return;
        }

        CampfireData best = null;
        for (CampfireData data : inRange) {
            applyEffects(player, data, s);
            if (best == null || data.getLevel() > best.getLevel()) {
                best = data;
            }
        }
        heal(player, best, s);
    }

    private void applyEffects(Player player, CampfireData data, Settings s) {
        if (data.getLevel() < 3) {
            LevelSettings ls = s.levels[data.getLevel()];
            addEffect(player, ls.effect(), ls.effectAmplifier());
        } else {
            if (data.hasRegen() && data.isRegenActive()) {
                addEffect(player, Compat.effect("regeneration"), s.regenAmplifier);
            }
            if (data.hasFireRes() && data.isFireResActive()) {
                addEffect(player, Compat.effect("fire_resistance"), s.fireResAmplifier);
            }
        }
    }

    private void addEffect(Player player, PotionEffectType type, int amplifier) {
        if (type != null) {
            player.addPotionEffect(new PotionEffect(type, 80, amplifier, true, false, true));
        }
    }

    @SuppressWarnings("deprecation")
    private void heal(Player player, CampfireData data, Settings s) {
        LevelSettings ls = s.levels[data.getLevel()];
        long now = System.currentTimeMillis();
        long last = lastHealTime.getOrDefault(player.getUniqueId(), 0L);
        if (now - last < ls.healIntervalSeconds() * 1000L) {
            return;
        }
        double max = Compat.maxHealth(player);
        double current = player.getHealth();
        if (current >= max) {
            return;
        }
        player.setHealth(Math.min(max, current + ls.healAmount()));
        lastHealTime.put(player.getUniqueId(), now);
        plugin.getLocaleManager().sendActionBar(player, "actionbar-healing");
        Compat.playSound(player, 0.4f, 1.2f, "BLOCK_CAMPFIRE_CRACKLE");
    }

    private void spawnAuraParticles(Location blockLoc, int level, double radius) {
        World world = blockLoc.getWorld();
        if (world == null) {
            return;
        }
        Particle particle = switch (level) {
            case 2 -> Compat.particle("SOUL_FIRE_FLAME");
            case 3 -> Compat.particle("END_ROD");
            default -> Compat.particle("FLAME");
        };
        if (particle == null) {
            return;
        }
        for (int i = 0; i < 8; i++) {
            double angle = Math.random() * 2 * Math.PI;
            double x = blockLoc.getX() + 0.5 + radius * Math.cos(angle);
            double z = blockLoc.getZ() + 0.5 + radius * Math.sin(angle);
            world.spawnParticle(particle, x, blockLoc.getY() + 0.2, z, 1, 0, 0.05, 0, 0.01);
        }
    }
}
