package com.mrkronick.auracamp.platform.paper;

import com.mrkronick.auracamp.platform.Platform;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class PaperPlatform implements Platform {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('\u00A7')
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private final JavaPlugin plugin;
    private final boolean folia;

    public PaperPlatform(JavaPlugin plugin) {
        this.plugin = plugin;
        this.folia = classExists("io.papermc.paper.threadedregions.RegionizedServer");
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Override
    public String name() {
        return folia ? "Paper API on Folia (regional schedulers)" : "Paper API (native schedulers)";
    }

    @Override
    public boolean isFolia() {
        return folia;
    }

    @Override
    public void selfTest() {
        Component c = noItalic(LEGACY.deserialize("\u00A7aself-test"));
        if (c == null || LEGACY.serialize(c).isEmpty()) {
            throw new IllegalStateException("Adventure self-test failed");
        }
    }

    @Override
    public void runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> task.run(),
                Math.max(1L, delayTicks), Math.max(1L, periodTicks));
    }

    @Override
    public void runAtLocation(Location location, Runnable task) {
        Bukkit.getRegionScheduler().execute(plugin, location, task);
    }

    @Override
    public boolean isOwnedByCurrentRegion(Location location) {
        return Bukkit.isOwnedByCurrentRegion(location);
    }

    @Override
    public void runForEntity(Entity entity, Runnable task) {
        entity.getScheduler().run(plugin, t -> task.run(), null);
    }

    @Override
    public void runForEntityTimer(Entity entity, Runnable task, Runnable retired, long delayTicks, long periodTicks) {
        entity.getScheduler().runAtFixedRate(plugin, t -> task.run(), retired,
                Math.max(1L, delayTicks), Math.max(1L, periodTicks));
    }

    @Override
    public void sendMessage(CommandSender sender, String legacyText) {
        sender.sendMessage(LEGACY.deserialize(legacyText));
    }

    @Override
    public void sendActionBar(Player player, String legacyText) {
        player.sendActionBar(LEGACY.deserialize(legacyText));
    }

    @Override
    public Inventory createInventory(InventoryHolder holder, int size, String legacyTitle) {
        return Bukkit.createInventory(holder, size, LEGACY.deserialize(legacyTitle));
    }

    @Override
    public void setNameAndLore(ItemMeta meta, String legacyName, List<String> legacyLore) {
        meta.displayName(noItalic(LEGACY.deserialize(legacyName)));
        List<Component> lore = new ArrayList<>(legacyLore.size());
        for (String line : legacyLore) {
            lore.add(noItalic(LEGACY.deserialize(line)));
        }
        meta.lore(lore);
    }

    private static Component noItalic(Component component) {
        return Component.empty().decoration(TextDecoration.ITALIC, false).append(component);
    }

    @Override
    public void loadChunkThen(Location location, Runnable atLocation, Runnable onFail) {
        World world = location.getWorld();
        if (world == null) {
            onFail.run();
            return;
        }
        world.getChunkAtAsync(location).thenAccept(chunk -> {
            if (chunk == null) {
                onFail.run();
            } else {
                runAtLocation(location, atLocation);
            }
        }).exceptionally(ex -> {
            onFail.run();
            return null;
        });
    }

    @Override
    public void teleport(Player player, Location destination, Consumer<Boolean> callback) {
        player.teleportAsync(destination).thenAccept(callback).exceptionally(ex -> {
            callback.accept(false);
            return null;
        });
    }
}
