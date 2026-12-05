package com.donutspawners.gui;

import com.donutspawners.DonutSpawners;
import com.donutspawners.models.StackedSpawner;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class SpawnerGUI implements InventoryHolder {
    private final DonutSpawners plugin;
    private final StackedSpawner spawner;
    private final Inventory inventory;

    public SpawnerGUI(DonutSpawners plugin, StackedSpawner spawner) {
        this.plugin = plugin;
        this.spawner = spawner;
        String title = spawner.getAmount() + " " + spawner.getType().getDisplayName() + " Spawner";
        this.inventory = Bukkit.createInventory(this, 27, Component.text(title, NamedTextColor.DARK_GRAY));
        setupItems();
    }

    private void setupItems() {
        // Slot 11: Chest (Open Loot Storage)
        ItemStack chest = new ItemStack(Material.CHEST);
        ItemMeta chestMeta = chest.getItemMeta();
        chestMeta.displayName(Component.text("Spawner Storage", NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false));
        chestMeta.lore(List.of(
                Component.text("Click to view, collect, or sell loot.", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Stored Items: " + spawner.getTotalStoredItems() + " / " + plugin.getSpawnerManager().getMaxCapacity(spawner), NamedTextColor.YELLOW)
                        .decoration(TextDecoration.ITALIC, false)
        ));
        chest.setItemMeta(chestMeta);
        inventory.setItem(11, chest);

        // Slot 13: Mob Head / Icon (Spawner Info)
        ItemStack infoItem = new ItemStack(spawner.getType().getIconMaterial());
        ItemMeta infoMeta = infoItem.getItemMeta();
        int maxStack = plugin.getSpawnerManager().getMaxStack();
        int interval = plugin.getSpawnerManager().getIntervalSeconds();
        int maxCap = plugin.getSpawnerManager().getMaxCapacity(spawner);

        infoMeta.displayName(Component.text(spawner.getType().getDisplayName() + " Spawner Info", NamedTextColor.AQUA)
                .decoration(TextDecoration.ITALIC, false));
        infoMeta.lore(List.of(
                Component.text("Stack Size: ", NamedTextColor.GRAY)
                        .append(Component.text(spawner.getAmount() + " / " + maxStack, NamedTextColor.WHITE))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Spawn Rate: ", NamedTextColor.GRAY)
                        .append(Component.text("Every " + interval + "s (x" + spawner.getAmount() + ")", NamedTextColor.GREEN))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Storage Capacity: ", NamedTextColor.GRAY)
                        .append(Component.text(spawner.getTotalStoredItems() + " / " + maxCap, NamedTextColor.YELLOW))
                        .decoration(TextDecoration.ITALIC, false)
        ));
        infoItem.setItemMeta(infoMeta);
        inventory.setItem(13, infoItem);

        // Slot 15: Bottle o' Enchanting (Claim XP)
        ItemStack xpBottle = new ItemStack(Material.EXPERIENCE_BOTTLE);
        ItemMeta xpMeta = xpBottle.getItemMeta();
        xpMeta.displayName(Component.text("Collect XP", NamedTextColor.GREEN)
                .decoration(TextDecoration.ITALIC, false));
        xpMeta.lore(List.of(
                Component.text("Stored XP: ", NamedTextColor.GRAY)
                        .append(Component.text(spawner.getStoredXp() + " XP", NamedTextColor.GREEN))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Click to claim all accumulated XP.", NamedTextColor.YELLOW)
                        .decoration(TextDecoration.ITALIC, false)
        ));
        xpBottle.setItemMeta(xpMeta);
        inventory.setItem(15, xpBottle);
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public StackedSpawner getSpawner() { return spawner; }

    @Override
    public Inventory getInventory() { return inventory; }
    }
