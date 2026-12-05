package com.donutspawners.managers;

import com.donutspawners.DonutSpawners;
import com.donutspawners.models.SpawnerType;
import com.donutspawners.models.StackedSpawner;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class SpawnerManager {
    private final DonutSpawners plugin;
    private final Map<Location, StackedSpawner> spawners = new HashMap<>();
    private final NamespacedKey stackKey;
    private final NamespacedKey typeKey;
    private final File dataFile;

    public SpawnerManager(DonutSpawners plugin) {
        this.plugin = plugin;
        this.stackKey = new NamespacedKey(plugin, "spawner_stack");
        this.typeKey = new NamespacedKey(plugin, "spawner_type");
        this.dataFile = new File(plugin.getDataFolder(), "spawners.yml");
        loadSpawners();
        startGenerationTask();
    }

    public int getMaxStack() {
        return plugin.getConfig().getInt("settings.max-stack-size", 500);
    }

    public int getIntervalSeconds() {
        return plugin.getConfig().getInt("settings.generation-interval-seconds", 15);
    }

    public int getMaxCapacity(StackedSpawner spawner) {
        int perSpawner = plugin.getConfig().getInt("settings.max-storage-items-per-spawner", 64);
        return spawner.getAmount() * perSpawner;
    }

    public StackedSpawner getSpawner(Location loc) {
        return spawners.get(loc.getBlock().getLocation());
    }

    public void addSpawner(StackedSpawner spawner) {
        spawners.put(spawner.getLocation().getBlock().getLocation(), spawner);
    }

    public void removeSpawner(Location loc) {
        spawners.remove(loc.getBlock().getLocation());
    }

    public ItemStack createSpawnerItem(SpawnerType type, int amount) {
        ItemStack item = new ItemStack(Material.SPAWNER, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof BlockStateMeta blockMeta) {
            CreatureSpawner cs = (CreatureSpawner) blockMeta.getBlockState();
            cs.setSpawnedType(type.getEntityType());
            blockMeta.setBlockState(cs);
        }
        meta.displayName(Component.text(amount + "x " + type.getDisplayName() + " Spawner", NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false));
        meta.getPersistentDataContainer().set(stackKey, PersistentDataType.INTEGER, amount);
        meta.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING, type.name());
        item.setItemMeta(meta);
        return item;
    }

    public SpawnerType extractSpawnerType(ItemStack item) {
        if (item == null || item.getType() != Material.SPAWNER) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String storedType = meta.getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
            if (storedType != null) {
                return SpawnerType.fromString(storedType);
            }
            if (meta instanceof BlockStateMeta blockMeta && blockMeta.getBlockState() instanceof CreatureSpawner cs) {
                return SpawnerType.fromEntityType(cs.getSpawnedType());
            }
        }
        return null;
    }

    public int extractStackAmount(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 1;
        return item.getItemMeta().getPersistentDataContainer().getOrDefault(stackKey, PersistentDataType.INTEGER, 1);
    }

    private void startGenerationTask() {
        long ticks = getIntervalSeconds() * 20L;
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (StackedSpawner spawner : spawners.values()) {
                int maxCap = getMaxCapacity(spawner);
                int currentItems = spawner.getTotalStoredItems();
                if (currentItems >= maxCap) continue; // Storage full, pause generation

                int amount = spawner.getAmount();
                int xpPerCycle = plugin.getConfig().getInt("xp-per-cycle." + spawner.getType().name(), 5);
                spawner.addXp(xpPerCycle * amount);

                List<Material> drops = spawner.getType().getDrops();
                int spaceLeft = maxCap - currentItems;
                int generatedTotal = 0;

                for (Material drop : drops) {
                    int rolled = ThreadLocalRandom.current().nextInt(1, 3) * amount;
                    int toAdd = Math.min(rolled, spaceLeft - generatedTotal);
                    if (toAdd > 0) {
                        spawner.addLoot(drop, toAdd);
                        generatedTotal += toAdd;
                    }
                    if (generatedTotal >= spaceLeft) break;
                }
            }
        }, ticks, ticks);
    }

    public void saveSpawners() {
        YamlConfiguration cfg = new YamlConfiguration();
        int idx = 0;
        for (StackedSpawner spawner : spawners.values()) {
            String path = "spawners." + idx++;
            Location loc = spawner.getLocation();
            if (loc.getWorld() == null) continue;
            cfg.set(path + ".world", loc.getWorld().getName());
            cfg.set(path + ".x", loc.getBlockX());
            cfg.set(path + ".y", loc.getBlockY());
            cfg.set(path + ".z", loc.getBlockZ());
            cfg.set(path + ".type", spawner.getType().name());
            cfg.set(path + ".amount", spawner.getAmount());
            cfg.set(path + ".xp", spawner.getStoredXp());
            for (Map.Entry<Material, Integer> entry : spawner.getStoredLoot().entrySet()) {
                cfg.set(path + ".loot." + entry.getKey().name(), entry.getValue());
            }
        }
        try {
            cfg.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save spawners.yml: " + e.getMessage());
        }
    }

    private void loadSpawners() {
        if (!dataFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection sec = cfg.getConfigurationSection("spawners");
        if (sec == null) return;

        for (String key : sec.getKeys(false)) {
            String worldName = sec.getString(key + ".world");
            World world = worldName != null ? Bukkit.getWorld(worldName) : null;
            if (world == null) continue;

            Location loc = new Location(world,
                    sec.getInt(key + ".x"),
                    sec.getInt(key + ".y"),
                    sec.getInt(key + ".z"));
            SpawnerType type = SpawnerType.fromString(sec.getString(key + ".type"));
            if (type == null) continue;

            int amount = sec.getInt(key + ".amount", 1);
            StackedSpawner spawner = new StackedSpawner(loc, type, amount);
            spawner.addXp(sec.getInt(key + ".xp", 0));

            ConfigurationSection lootSec = sec.getConfigurationSection(key + ".loot");
            if (lootSec != null) {
                for (String matKey : lootSec.getKeys(false)) {
                    Material mat = Material.matchMaterial(matKey);
                    if (mat != null) {
                        spawner.addLoot(mat, lootSec.getInt(matKey));
                    }
                }
            }
            spawners.put(loc, spawner);
        }
    }
                                        }
  
