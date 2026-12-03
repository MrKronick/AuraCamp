package com.mrkronick.auracamp.platform;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.function.Consumer;

public interface Platform {

    String name();

    boolean isFolia();

    default void selfTest() {
    }

    void runGlobalTimer(Runnable task, long delayTicks, long periodTicks);

    void runAtLocation(Location location, Runnable task);

    boolean isOwnedByCurrentRegion(Location location);

    void runForEntity(Entity entity, Runnable task);

    void runForEntityTimer(Entity entity, Runnable task, Runnable retired, long delayTicks, long periodTicks);

    void sendMessage(CommandSender sender, String legacyText);

    void sendActionBar(Player player, String legacyText);

    Inventory createInventory(InventoryHolder holder, int size, String legacyTitle);

    void setNameAndLore(ItemMeta meta, String legacyName, List<String> legacyLore);

    void loadChunkThen(Location location, Runnable atLocation, Runnable onFail);

    void teleport(Player player, Location destination, Consumer<Boolean> callback);
}
