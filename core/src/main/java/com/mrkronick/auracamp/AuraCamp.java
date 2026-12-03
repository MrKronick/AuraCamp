package com.mrkronick.auracamp;

import com.mrkronick.auracamp.command.CampCommand;
import com.mrkronick.auracamp.config.ConfigManager;
import com.mrkronick.auracamp.config.LocaleManager;
import com.mrkronick.auracamp.listener.CampListener;
import com.mrkronick.auracamp.listener.CombatListener;
import com.mrkronick.auracamp.listener.ProtectionListener;
import com.mrkronick.auracamp.manager.CampManager;
import com.mrkronick.auracamp.manager.CombatManager;
import com.mrkronick.auracamp.platform.Platform;
import com.mrkronick.auracamp.util.Banner;
import com.mrkronick.auracamp.util.PlatformScheduler;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public class AuraCamp extends JavaPlugin {

    private static final String PAPER_ADAPTER = "com.mrkronick.auracamp.platform.paper.PaperPlatform";
    private static final String SPIGOT_ADAPTER = "com.mrkronick.auracamp.platform.spigot.SpigotPlatform";

    private Platform platform;
    private ConfigManager configManager;
    private LocaleManager localeManager;
    private CombatManager combatManager;
    private CampManager campManager;

    @Override
    public void onEnable() {
        long startedAt = System.nanoTime();
        List<String> steps = new ArrayList<>();

        this.platform = createPlatform();
        if (platform == null) {
            getLogger().severe("No compatible platform adapter for this server (" + getServer().getVersion()
                    + "). AuraCamp supports Paper/Purpur/Folia and Spigot 1.21+. Disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        PlatformScheduler.init(platform);
        steps.add("Platform adapter ready");

        this.configManager = new ConfigManager(this);
        steps.add("Configuration loaded");
        this.localeManager = new LocaleManager(this);
        steps.add("Locale loaded");
        this.combatManager = new CombatManager(this);
        this.campManager = new CampManager(this);
        steps.add("Camp registry created");

        getServer().getPluginManager().registerEvents(new CampListener(this), this);
        getServer().getPluginManager().registerEvents(new CombatListener(this), this);
        getServer().getPluginManager().registerEvents(new ProtectionListener(this), this);
        steps.add("Listeners registered");

        PluginCommand cpCommand = getCommand("cp");
        if (cpCommand != null) {
            CampCommand executor = new CampCommand(this);
            cpCommand.setExecutor(executor);
            cpCommand.setTabCompleter(executor);
            steps.add("Command /cp registered");
        }

        campManager.start();
        steps.add("Aura tasks started");

        Banner.printStart(this, steps, startedAt);
    }

    @Override
    public void onDisable() {
        if (platform != null && configManager != null) {
            Banner.printStop(this);
        }
    }

    private Platform createPlatform() {
        boolean paperApi = classExists("io.papermc.paper.threadedregions.scheduler.RegionScheduler");
        boolean folia = classExists("io.papermc.paper.threadedregions.RegionizedServer");

        if (paperApi) {
            Platform paper = instantiate(PAPER_ADAPTER);
            if (paper != null) {
                return paper;
            }
            if (folia) {
                return null;
            }
            getLogger().warning("Paper adapter could not be loaded, falling back to the Spigot adapter.");
        }
        return instantiate(SPIGOT_ADAPTER);
    }

    private Platform instantiate(String className) {
        try {
            Class<?> type = Class.forName(className, true, getClass().getClassLoader());
            Platform adapter = (Platform) type.getConstructor(JavaPlugin.class).newInstance(this);
            adapter.selfTest();
            return adapter;
        } catch (Throwable t) {
            getLogger().warning("Adapter " + className + " is not usable here: " + t);
            return null;
        }
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public Platform getPlatform() {
        return platform;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public LocaleManager getLocaleManager() {
        return localeManager;
    }

    public CombatManager getCombatManager() {
        return combatManager;
    }

    public CampManager getCampManager() {
        return campManager;
    }
}
