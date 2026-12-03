package com.mrkronick.auracamp.gui;

import com.mrkronick.auracamp.AuraCamp;
import com.mrkronick.auracamp.config.ConfigManager.LevelSettings;
import com.mrkronick.auracamp.config.ConfigManager.Settings;
import com.mrkronick.auracamp.config.LocaleManager;
import com.mrkronick.auracamp.model.CampfireData;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Locale;

public final class CampGUI {

    public static final int SLOT_UPGRADE_OR_SHOP = 11;
    public static final int SLOT_SHIELD = 13;
    public static final int SLOT_COMPASS = 15;

    public static final int SHOP_REGEN = 10;
    public static final int SHOP_FIRERES = 11;
    public static final int SHOP_MOBPROT = 12;
    public static final int SHOP_FULLPROT = 13;
    public static final int SHOP_RADIUS = 15;
    public static final int SHOP_MEMBERS = 16;
    public static final int SHOP_BACK = 22;

    private CampGUI() {
    }

    public static void openMain(AuraCamp plugin, Player player, CampfireData data) {
        CampMenuHolder holder = new CampMenuHolder(CampMenuHolder.Type.MAIN, data.getKey());
        String title = plugin.getLocaleManager().text("gui.title-vanilla",
                "level", String.valueOf(data.getLevel()));
        Inventory inv = plugin.getPlatform().createInventory(holder, 27, title);
        holder.setInventory(inv);
        populateMain(plugin, inv, data);
        player.openInventory(inv);
    }

    public static void openShop(AuraCamp plugin, Player player, CampfireData data) {
        CampMenuHolder holder = new CampMenuHolder(CampMenuHolder.Type.SHOP, data.getKey());
        Inventory inv = plugin.getPlatform().createInventory(holder, 27, plugin.getLocaleManager().text("gui.title-shop"));
        holder.setInventory(inv);
        populateShop(plugin, inv, data);
        player.openInventory(inv);
    }

    public static void refresh(AuraCamp plugin, CampMenuHolder holder, CampfireData data) {
        Inventory inv = holder.getInventory();
        if (inv == null) {
            return;
        }
        if (holder.getType() == CampMenuHolder.Type.MAIN) {
            populateMain(plugin, inv, data);
        } else {
            populateShop(plugin, inv, data);
        }
    }

    private static void populateMain(AuraCamp plugin, Inventory inv, CampfireData data) {
        LocaleManager lm = plugin.getLocaleManager();
        Settings s = plugin.getConfigManager().settings();
        fillBackground(plugin, inv);

        int level = data.getLevel();
        if (level < 3) {
            LevelSettings next = s.levels[level + 1];
            inv.setItem(SLOT_UPGRADE_OR_SHOP, item(plugin, next.upgradeMaterial(),
                    lm.text("gui.upgrade-name", "level", String.valueOf(level + 1)),
                    lm.lines("gui.upgrade-lore",
                            "level", String.valueOf(level + 1),
                            "amount", String.valueOf(next.upgradeAmount()),
                            "item", pretty(next.upgradeMaterial()))));
        } else {
            inv.setItem(SLOT_UPGRADE_OR_SHOP, item(plugin, Material.DIAMOND,
                    lm.text("gui.shop-button-name"),
                    lm.lines("gui.shop-button-lore")));
        }

        boolean on = data.isShieldEnabled();
        inv.setItem(SLOT_SHIELD, item(plugin, on ? Material.SHIELD : Material.BARRIER,
                lm.text(on ? "gui.shield-on-name" : "gui.shield-off-name"),
                lm.lines("gui.shield-lore",
                        "hp", String.valueOf(data.getShieldHealth()),
                        "max", String.valueOf(s.levels[level].shieldHp()))));

        if (level >= 3) {
            inv.setItem(SLOT_COMPASS, item(plugin, Material.COMPASS,
                    lm.text("gui.compass-name"),
                    lm.lines("gui.compass-lore")));
        }
    }

    private static void populateShop(AuraCamp plugin, Inventory inv, CampfireData data) {
        LocaleManager lm = plugin.getLocaleManager();
        Settings s = plugin.getConfigManager().settings();
        fillBackground(plugin, inv);

        inv.setItem(SHOP_REGEN, toggleItem(plugin, lm, s, Material.GHAST_TEAR, "shop-items.regen-name",
                data.hasRegen(), data.isRegenActive(), s.regenCost));
        inv.setItem(SHOP_FIRERES, toggleItem(plugin, lm, s, Material.MAGMA_CREAM, "shop-items.fireres-name",
                data.hasFireRes(), data.isFireResActive(), s.fireResCost));
        inv.setItem(SHOP_MOBPROT, toggleItem(plugin, lm, s, Material.ZOMBIE_HEAD, "shop-items.mobprot-name",
                data.hasMobProt(), data.isMobProtActive(), s.mobProtCost));
        inv.setItem(SHOP_FULLPROT, toggleItem(plugin, lm, s, Material.TOTEM_OF_UNDYING, "shop-items.fullprot-name",
                data.hasFullProt(), data.isFullProtActive(), s.fullProtCost));

        int radTier = data.getRadiusTier();
        boolean radMaxed = radTier >= 3;
        int shownRadTier = radMaxed ? 3 : radTier + 1;
        inv.setItem(SHOP_RADIUS, tierItem(plugin, lm, s, Material.BEACON,
                lm.text("shop-items.radius-name", "radius",
                        String.valueOf((int) s.radiusTiers[shownRadTier].radius())),
                radMaxed, radMaxed ? 0 : s.radiusTiers[shownRadTier].cost()));

        int memTier = data.getMemberTier();
        boolean memMaxed = memTier >= 2;
        int shownMemTier = memMaxed ? 2 : memTier + 1;
        inv.setItem(SHOP_MEMBERS, tierItem(plugin, lm, s, Material.PLAYER_HEAD,
                lm.text("shop-items.members-name", "max",
                        String.valueOf(s.memberTiers[shownMemTier].maxMembers())),
                memMaxed, memMaxed ? 0 : s.memberTiers[shownMemTier].cost()));

        inv.setItem(SHOP_BACK, item(plugin, Material.ARROW, lm.text("gui.back-button"), List.of()));
    }

    private static ItemStack toggleItem(AuraCamp plugin, LocaleManager lm, Settings s, Material icon, String nameKey,
                                        boolean unlocked, boolean active, int cost) {
        String status = !unlocked
                ? lm.text("shop-items.status-locked", "cost", String.valueOf(cost), "currency", pretty(s.currency))
                : lm.text(active ? "shop-items.status-unlocked-active" : "shop-items.status-unlocked-inactive");
        return item(plugin, icon, lm.text(nameKey), List.of(status));
    }

    private static ItemStack tierItem(AuraCamp plugin, LocaleManager lm, Settings s, Material icon, String name,
                                      boolean maxed, int cost) {
        String status = maxed
                ? lm.text("shop-items.status-maxed")
                : lm.text("shop-items.status-locked", "cost", String.valueOf(cost), "currency", pretty(s.currency));
        return item(plugin, icon, name, List.of(status));
    }

    private static ItemStack item(AuraCamp plugin, Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            plugin.getPlatform().setNameAndLore(meta, name, lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private static void fillBackground(AuraCamp plugin, Inventory inv) {
        ItemStack bg = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = bg.getItemMeta();
        if (meta != null) {
            plugin.getPlatform().setNameAndLore(meta, " ", List.of());
            bg.setItemMeta(meta);
        }
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, bg.clone());
        }
    }

    public static String pretty(Material material) {
        String[] parts = material.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }
}
