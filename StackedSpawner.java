package com.donutspawners.models;

import org.bukkit.Location;
import org.bukkit.Material;

import java.util.EnumMap;
import java.util.Map;

public class StackedSpawner {
    private final Location location;
    private final SpawnerType type;
    private int amount;
    private int storedXp;
    private final Map<Material, Integer> storedLoot;

    public StackedSpawner(Location location, SpawnerType type, int amount) {
        this.location = location;
        this.type = type;
        this.amount = amount;
        this.storedXp = 0;
        this.storedLoot = new EnumMap<>(Material.class);
    }

    public Location getLocation() { return location; }
    public SpawnerType getType() { return type; }
    public int getAmount() { return amount; }
    public void setAmount(int amount) { this.amount = amount; }

    public int getStoredXp() { return storedXp; }
    public void addXp(int xp) { this.storedXp += xp; }
    public int claimXp() {
        int xp = this.storedXp;
        this.storedXp = 0;
        return xp;
    }

    public Map<Material, Integer> getStoredLoot() { return storedLoot; }

    public int getTotalStoredItems() {
        return storedLoot.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void addLoot(Material material, int count) {
        storedLoot.put(material, storedLoot.getOrDefault(material, 0) + count);
    }

    public void clearLoot() {
        storedLoot.clear();
    }
}
