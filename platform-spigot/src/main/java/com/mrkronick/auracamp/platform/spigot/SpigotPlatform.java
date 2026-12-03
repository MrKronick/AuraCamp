package com.mrkronick.auracamp.platform.spigot;

import com.mrkronick.auracamp.platform.Platform;
import com.mrkronick.auracamp.text.Text;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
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
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class SpigotPlatform implements Platform {

    private final JavaPlugin plugin;

    public SpigotPlatform(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String name() {
        return "Spigot (Bukkit scheduler, legacy text)";
    }

    @Override
    public boolean isFolia() {
        return false;
    }

    private void runSync(Runnable task) {
        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    @Override
    public void runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        Bukkit.getScheduler().runTaskTimer(plugin, task, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
    }

    @Override
    public void runAtLocation(Location location, Runnable task) {
        runSync(task);
    }

    @Override
    public boolean isOwnedByCurrentRegion(Location location) {
        return Bukkit.isPrimaryThread();
    }

    @Override
    public void runForEntity(Entity entity, Runnable task) {
        runSync(task);
    }

    @Override
    public void runForEntityTimer(Entity entity, Runnable task, Runnable retired, long delayTicks, long periodTicks) {
        new BukkitRunnable() {
            @Override
            public void run() {
                boolean gone = entity instanceof Player p ? !p.isOnline() : !entity.isValid();
                if (gone) {
                    cancel();
                    retired.run();
                    return;
                }
                task.run();
            }
        }.runTaskTimer(plugin, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
    }

    @Override
    public void sendMessage(CommandSender sender, String legacyText) {
        sender.sendMessage(legacyText);
    }

    @Override
    public void sendActionBar(Player player, String legacyText) {
        try {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(legacyText));
        } catch (Throwable t) {

            player.sendMessage(legacyText);
        }
    }

    @Override
    public Inventory createInventory(InventoryHolder holder, int size, String legacyTitle) {
        return Bukkit.createInventory(holder, size, legacyTitle);
    }

    @Override
    public void setNameAndLore(ItemMeta meta, String legacyName, List<String> legacyLore) {

        String reset = String.valueOf(Text.SECTION) + 'r';
        meta.setDisplayName(reset + legacyName);
        List<String> lore = new ArrayList<>(legacyLore.size());
        for (String line : legacyLore) {
            lore.add(reset + line);
        }
        meta.setLore(lore);
    }

    @Override
    public void loadChunkThen(Location location, Runnable atLocation, Runnable onFail) {
        World world = location.getWorld();
        if (world == null) {
            onFail.run();
            return;
        }
        runSync(() -> {
            try {
                world.getChunkAt(location).load(true);
            } catch (RuntimeException e) {
                onFail.run();
                return;
            }
            atLocation.run();
        });
    }

    @Override
    public void teleport(Player player, Location destination, Consumer<Boolean> callback) {
        callback.accept(player.teleport(destination));
    }
}
