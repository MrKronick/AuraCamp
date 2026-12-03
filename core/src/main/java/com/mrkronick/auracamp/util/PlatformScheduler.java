package com.mrkronick.auracamp.util;

import com.mrkronick.auracamp.platform.Platform;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.function.Consumer;

public final class PlatformScheduler {

    private static volatile Platform platform;

    private PlatformScheduler() {
    }

    public static void init(Platform p) {
        platform = p;
    }

    public static boolean isFolia() {
        return platform.isFolia();
    }

    public static void runGlobalTimer(Plugin plugin, Runnable task, long delayTicks, long periodTicks) {
        platform.runGlobalTimer(task, delayTicks, periodTicks);
    }

    public static void runAtLocation(Plugin plugin, Location location, Runnable task) {
        platform.runAtLocation(location, task);
    }

    public static void runAtLocationNowOrLater(Plugin plugin, Location location, Runnable task) {
        if (platform.isOwnedByCurrentRegion(location)) {
            task.run();
        } else {
            platform.runAtLocation(location, task);
        }
    }

    public static void runForEntity(Plugin plugin, Entity entity, Runnable task) {
        platform.runForEntity(entity, task);
    }

    public static void runForEntityTimer(Plugin plugin, Entity entity, Runnable task, Runnable retired,
                                         long delayTicks, long periodTicks) {
        platform.runForEntityTimer(entity, task, retired, delayTicks, periodTicks);
    }

    public static void loadChunkThen(Location location, Runnable atLocation, Runnable onFail) {
        platform.loadChunkThen(location, atLocation, onFail);
    }

    public static void teleport(Player player, Location destination, Consumer<Boolean> callback) {
        platform.teleport(player, destination, callback);
    }
}
