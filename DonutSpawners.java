package com.donutspawners;

import com.donutspawners.commands.SellCommand;
import com.donutspawners.listeners.GUIListener;
import com.donutspawners.listeners.SpawnerListener;
import com.donutspawners.managers.EconomyPriceManager;
import com.donutspawners.managers.SpawnerManager;
import org.bukkit.plugin.java.JavaPlugin;

public class DonutSpawners extends JavaPlugin {
    private SpawnerManager spawnerManager;
    private EconomyPriceManager economyPriceManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.economyPriceManager = new EconomyPriceManager(this);
        this.spawnerManager = new SpawnerManager(this);

        getServer().getPluginManager().registerEvents(new SpawnerListener(this), this);
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);

        SellCommand sellCommand = new SellCommand(this);
        getCommand("sell").setExecutor(sellCommand);
        getCommand("donutspawner").setExecutor(sellCommand);

        getLogger().info("DonutSpawners enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (spawnerManager != null) {
            spawnerManager.saveSpawners();
        }
    }

    public SpawnerManager getSpawnerManager() { return spawnerManager; }
    public EconomyPriceManager getEconomyPriceManager() { return economyPriceManager; }
}
