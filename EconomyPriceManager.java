package com.donutspawners.managers;

import com.donutspawners.DonutSpawners;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.io.File;
import java.util.EnumMap;
import java.util.Map;

public class EconomyPriceManager {
    private final DonutSpawners plugin;
    private Economy economy;
    private final Map<Material, Double> priceMap = new EnumMap<>(Material.class);

    public EconomyPriceManager(DonutSpawners plugin) {
        this.plugin = plugin;
        setupEconomy();
        loadPrices();
    }

    private void setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) return;
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            economy = rsp.getProvider();
        }
    }

    public void loadPrices() {
        priceMap.clear();
        // Load base prices from config.yml
        if (plugin.getConfig().isConfigurationSection("prices")) {
            for (String key : plugin.getConfig().getConfigurationSection("prices").getKeys(false)) {
                Material mat = Material.matchMaterial(key);
                if (mat != null) {
                    priceMap.put(mat, plugin.getConfig().getDouble("prices." + key));
                }
            }
        }

        // Override with zShop prices if zShop folder exists
        File zShopFolder = new File(plugin.getDataFolder().getParentFile(), "zShop");
        if (zShopFolder.exists() && zShopFolder.isDirectory()) {
            File[] files = zShopFolder.listFiles((dir, name) -> name.endsWith(".yml"));
            if (files != null) {
                for (File file : files) {
                    YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
                    if (cfg.isConfigurationSection("items")) {
                        for (String itemKey : cfg.getConfigurationSection("items").getKeys(false)) {
                            String matName = cfg.getString("items." + itemKey + ".item.material");
                            double sellPrice = cfg.getDouble("items." + itemKey + ".sellPrice", -1);
                            if (matName != null && sellPrice > 0) {
                                Material mat = Material.matchMaterial(matName);
                                if (mat != null && priceMap.containsKey(mat)) {
                                    priceMap.put(mat, sellPrice);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public double getUnitPrice(Material material) {
        return priceMap.getOrDefault(material, 0.0);
    }

    public double calculateLootValue(Map<Material, Integer> loot) {
        double total = 0.0;
        for (Map.Entry<Material, Integer> entry : loot.entrySet()) {
            total += getUnitPrice(entry.getKey()) * entry.getValue();
        }
        return total;
    }

    public double calculateInventoryValue(Player player) {
        double total = 0.0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && priceMap.containsKey(item.getType())) {
                total += priceMap.get(item.getType()) * item.getAmount();
            }
        }
        return total;
    }

    public double sellInventoryLoot(Player player) {
        double total = 0.0;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item != null && priceMap.containsKey(item.getType())) {
                total += priceMap.get(item.getType()) * item.getAmount();
                player.getInventory().setItem(i, null);
            }
        }
        if (total > 0) {
            deposit(player, total);
        }
        return total;
    }

    public void deposit(Player player, double amount) {
        if (economy != null && amount > 0) {
            economy.depositPlayer(player, amount);
        }
    }
}
