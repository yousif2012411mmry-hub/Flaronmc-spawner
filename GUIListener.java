package com.donutspawners.listeners;

import com.donutspawners.DonutSpawners;
import com.donutspawners.gui.LootGUI;
import com.donutspawners.gui.SpawnerGUI;
import com.donutspawners.models.StackedSpawner;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class GUIListener implements Listener {
    private final DonutSpawners plugin;

    public GUIListener(DonutSpawners plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        // Main Spawner GUI
        if (event.getInventory().getHolder() instanceof SpawnerGUI spawnerGUI) {
            event.setCancelled(true);
            StackedSpawner spawner = spawnerGUI.getSpawner();
            int slot = event.getRawSlot();

            if (slot == 11) {
                // Open Loot GUI
                new LootGUI(plugin, spawner).open(player);
            } else if (slot == 15) {
                // Claim XP
                int xp = spawner.claimXp();
                if (xp > 0) {
                    player.giveExp(xp);
                    player.sendMessage(Component.text("Collected " + xp + " XP from spawner!", NamedTextColor.GREEN));
                    new SpawnerGUI(plugin, spawner).open(player);
                } else {
                    player.sendMessage(Component.text("No XP stored yet.", NamedTextColor.RED));
                }
            }
            return;
        }

        // Loot Storage GUI
        if (event.getInventory().getHolder() instanceof LootGUI lootGUI) {
            event.setCancelled(true);
            StackedSpawner spawner = lootGUI.getSpawner();
            int slot = event.getRawSlot();

            // Back button
            if (slot == 45) {
                new SpawnerGUI(plugin, spawner).open(player);
                return;
            }

            // Sell All button
            if (slot == 49) {
                double totalValue = plugin.getEconomyPriceManager().calculateLootValue(spawner.getStoredLoot());
                if (totalValue <= 0) {
                    player.sendMessage(Component.text("There is no loot to sell!", NamedTextColor.RED));
                    return;
                }
                spawner.clearLoot();
                plugin.getEconomyPriceManager().deposit(player, totalValue);
                player.sendMessage(Component.text("Sold all spawner loot for $" + String.format("%.2f", totalValue) + "!", NamedTextColor.GREEN));
                lootGUI.setupItems();
                return;
            }

            // Collect clicked loot item into player inventory
            if (slot >= 0 && slot < 45) {
                ItemStack clicked = event.getCurrentItem();
                if (clicked == null || clicked.getType() == Material.AIR) return;

                Material mat = clicked.getType();
                int stored = spawner.getStoredLoot().getOrDefault(mat, 0);
                if (stored <= 0) return;

                int take = Math.min(stored, clicked.getAmount());
                HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(new ItemStack(mat, take));
                int notAdded = leftover.values().stream().mapToInt(ItemStack::getAmount).sum();
                int actuallyTaken = take - notAdded;

                if (actuallyTaken > 0) {
                    int remaining = stored - actuallyTaken;
                    if (remaining > 0) {
                        spawner.getStoredLoot().put(mat, remaining);
                    } else {
                        spawner.getStoredLoot().remove(mat);
                    }
                    lootGUI.setupItems();
                } else {
                    player.sendMessage(Component.text("Your inventory is full!", NamedTextColor.RED));
                }
            }
        }
    }
              }
