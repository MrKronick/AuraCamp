package com.mrkronick.auracamp.gui;

import com.mrkronick.auracamp.model.BlockKey;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class CampMenuHolder implements InventoryHolder {

    public enum Type { MAIN, SHOP }

    private final Type type;
    private final BlockKey key;
    private Inventory inventory;

    public CampMenuHolder(Type type, BlockKey key) {
        this.type = type;
        this.key = key;
    }

    public Type getType() {
        return type;
    }

    public BlockKey getKey() {
        return key;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
