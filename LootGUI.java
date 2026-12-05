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
import java.util.Map;

public class LootGUI implements InventoryHolder {
    private final DonutSpawners plugin;
    private final StackedSpawner spawner;
    private final Inventory inventory;

    public LootGUI(DonutSpawners plugin, StackedSpawner spawner) {
        this.plugin = plugin;
        this.spawner = spawner;
        String title = spawner.getType().getDisplayName() + " Storage (" + spawner.getAmount() + "x)";
        this.inventory = Bukkit.createInventory(this, 54, Component.text(title, NamedTextColor.DARK_GRAY));
        setupItems();
    }

    public void setupItems() {
        inventory.clear();

        // Populate stored loot in slots 0..44
        int slot = 0;
        for (Map.Entry<Material, Integer> entry : spawner.getStoredLoot().entrySet()) {
            int remaining = entry.getValue();
            Material mat = entry.getKey();
            while (remaining > 0 && slot < 45) {
                int stackSize = Math.min(remaining, mat.getMaxStackSize());
                inventory.setItem(slot++, new ItemStack(mat, stackSize));
                remaining -= stackSize;
            }
        }

        // Bottom bar filler (45..53)
        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta glassMeta = glass.getItemMeta();
        glassMeta.displayName(Component.empty());
        glass.setItemMeta(glassMeta);
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, glass);
        }

        // Slot 45: Back Button
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.displayName(Component.text("Back to Spawner", NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        back.setItemMeta(backMeta);
        inventory.setItem(45, back);

        // Slot 49: Sell All Button with Value Preview
        double totalValue = plugin.getEconomyPriceManager().calculateLootValue(spawner.getStoredLoot());
        ItemStack sellBtn = new ItemStack(Material.EMERALD);
        ItemMeta sellMeta = sellBtn.getItemMeta();
        sellMeta.displayName(Component.text("Sell All Loot", NamedTextColor.GREEN)
                .decoration(TextDecoration.ITALIC, false));
        sellMeta.lore(List.of(
                Component.text("Total Value: ", NamedTextColor.GRAY)
                        .append(Component.text("$" + String.format("%.2f", totalValue), NamedTextColor.GOLD))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Click to sell everything instantly!", NamedTextColor.YELLOW)
                        .decoration(TextDecoration.ITALIC, false)
        ));
        sellBtn.setItemMeta(sellMeta);
        inventory.setItem(49, sellBtn);
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public StackedSpawner getSpawner() { return spawner; }

    @Override
    public Inventory getInventory() { return inventory; }
}
