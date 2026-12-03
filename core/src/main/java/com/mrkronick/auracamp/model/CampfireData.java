package com.mrkronick.auracamp.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CampfireData {

    private final UUID campId;
    private final BlockKey key;
    private final UUID owner;
    private final Set<UUID> members = ConcurrentHashMap.newKeySet();

    private volatile int level;
    private volatile int shieldHealth;
    private volatile boolean shieldEnabled;
    private volatile long shieldTouchedAt;
    private volatile boolean lit;

    private volatile int radiusTier;
    private volatile int memberTier;

    private volatile boolean hasRegen;
    private volatile boolean regenActive;
    private volatile boolean hasFireRes;
    private volatile boolean fireResActive;
    private volatile boolean hasMobProt;
    private volatile boolean mobProtActive;
    private volatile boolean hasFullProt;
    private volatile boolean fullProtActive;

    public CampfireData(UUID campId, BlockKey key, UUID owner, int level, int shieldHealth, boolean shieldEnabled) {
        this.campId = campId;
        this.key = key;
        this.owner = owner;
        this.level = level;
        this.shieldHealth = shieldHealth;
        this.shieldEnabled = shieldEnabled;
        if (owner != null) {
            this.members.add(owner);
        }
    }

    public UUID getCampId() { return campId; }
    public BlockKey getKey() { return key; }
    public UUID getOwner() { return owner; }
    public boolean isOwner(UUID uuid) { return owner != null && owner.equals(uuid); }

    public Location getLocation() {
        World world = Bukkit.getWorld(key.world());
        return world == null ? null : new Location(world, key.x(), key.y(), key.z());
    }

    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }

    public int getShieldHealth() { return shieldHealth; }
    public void setShieldHealth(int shieldHealth) { this.shieldHealth = shieldHealth; }

    public boolean isShieldEnabled() { return shieldEnabled; }
    public void setShieldEnabled(boolean shieldEnabled) { this.shieldEnabled = shieldEnabled; }

    public boolean isShieldActive() { return shieldEnabled && shieldHealth > 0; }

    public long getShieldTouchedAt() { return shieldTouchedAt; }
    public void setShieldTouchedAt(long shieldTouchedAt) { this.shieldTouchedAt = shieldTouchedAt; }

    public boolean isLit() { return lit; }
    public void setLit(boolean lit) { this.lit = lit; }

    public Set<UUID> getMembers() { return Collections.unmodifiableSet(members); }
    public boolean isMember(UUID uuid) { return members.contains(uuid); }
    public void addMember(UUID uuid) { members.add(uuid); }

    public void removeMember(UUID uuid) {
        if (!isOwner(uuid)) {
            members.remove(uuid);
        }
    }

    public int getRadiusTier() { return radiusTier; }
    public void setRadiusTier(int radiusTier) { this.radiusTier = radiusTier; }

    public int getMemberTier() { return memberTier; }
    public void setMemberTier(int memberTier) { this.memberTier = memberTier; }

    public boolean hasRegen() { return hasRegen; }
    public void setHasRegen(boolean v) { this.hasRegen = v; }
    public boolean isRegenActive() { return regenActive; }
    public void setRegenActive(boolean v) { this.regenActive = v; }

    public boolean hasFireRes() { return hasFireRes; }
    public void setHasFireRes(boolean v) { this.hasFireRes = v; }
    public boolean isFireResActive() { return fireResActive; }
    public void setFireResActive(boolean v) { this.fireResActive = v; }

    public boolean hasMobProt() { return hasMobProt; }
    public void setHasMobProt(boolean v) { this.hasMobProt = v; }
    public boolean isMobProtActive() { return mobProtActive; }
    public void setMobProtActive(boolean v) { this.mobProtActive = v; }

    public boolean hasFullProt() { return hasFullProt; }
    public void setHasFullProt(boolean v) { this.hasFullProt = v; }
    public boolean isFullProtActive() { return fullProtActive; }
    public void setFullProtActive(boolean v) { this.fullProtActive = v; }
}
