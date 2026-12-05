package com.donutspawners.listeners;

import com.donutspawners.DonutSpawners;
import com.donutspawners.gui.SpawnerGUI;
import com.donutspawners.models.SpawnerType;
import com.donutspawners.models.StackedSpawner;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class SpawnerListener implements Listener {
    private final DonutSpawners plugin;

    public SpawnerListener(DonutSpawners plugin) {
        this.plugin = plugin;
    }

    // Cancel vanilla mob spawning for stacked spawners (Zero Lag)
    @EventHandler
    public void onVanillaSpawn(SpawnerSpawnEvent event) {
        if (plugin.getSpawnerManager().getSpawner(event.getSpawner().getLocation()) != null) {
            event.setCancelled(true);
        }
    }

    // Place new spawner (works with shop spawners too!)
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawnerPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        if (item.getType() != Material.SPAWNER) return;

        SpawnerType type = plugin.getSpawnerManager().extractSpawnerType(item);
        if (type == null) return;

        int stackAmount = Math.min(
                plugin.getSpawnerManager().extractStackAmount(item),
                plugin.getSpawnerManager().getMaxStack()
        );

        Block block = event.getBlockPlaced();
        if (block.getState() instanceof CreatureSpawner cs) {
            cs.setSpawnedType(type.getEntityType());
            cs.update();
        }

        StackedSpawner spawner = new StackedSpawner(block.getLocation(), type, stackAmount);
        plugin.getSpawnerManager().addSpawner(spawner);

        event.getPlayer().sendMessage(Component.text("Placed " + stackAmount + "x " + type.getDisplayName() + " Spawner!", NamedTextColor.GREEN));
    }

    // Right-click to stack or open GUI
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawnerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.SPAWNER) return;

        StackedSpawner spawner = plugin.getSpawnerManager().getSpawner(block.getLocation());
        if (spawner == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();

        // Check if holding same spawner type to stack
        if (hand.getType() == Material.SPAWNER) {
            SpawnerType handType = plugin.getSpawnerManager().extractSpawnerType(hand);
            if (handType == spawner.getType()) {
                int maxStack = plugin.getSpawnerManager().getMaxStack();
                if (spawner.getAmount() >= maxStack) {
                    player.sendMessage(Component.text("This spawner has reached the maximum stack limit (" + maxStack + ")!", NamedTextColor.RED));
                    return;
                }

                int itemStackVal = plugin.getSpawnerManager().extractStackAmount(hand);
                int totalToAdd = itemStackVal * hand.getAmount();
                int spaceAvailable = maxStack - spawner.getAmount();

                if (totalToAdd <= spaceAvailable) {
                    spawner.setAmount(spawner.getAmount() + totalToAdd);
                    player.getInventory().setItemInMainHand(null);
                } else {
                    spawner.setAmount(maxStack);
                    int leftover = totalToAdd - spaceAvailable;
                    player.getInventory().setItemInMainHand(plugin.getSpawnerManager().createSpawnerItem(handType, leftover));
                }

                player.sendMessage(Component.text("Stacked! Current stack: " + spawner.getAmount() + "x " + spawner.getType().getDisplayName() + " Spawner.", NamedTextColor.GREEN));
                return;
            }
        }

        // Otherwise open Spawner GUI
        new SpawnerGUI(plugin, spawner).open(player);
    }

    // Break spawner with Silk Touch
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawnerBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER) return;

        StackedSpawner spawner = plugin.getSpawnerManager().getSpawner(block.getLocation());
        if (spawner == null) return;

        Player player = event.getPlayer();
        boolean requireSilk = plugin.getConfig().getBoolean("settings.require-silk-touch", true);
        ItemStack tool = player.getInventory().getItemInMainHand();

        if (requireSilk && !tool.containsEnchantment(Enchantment.SILK_TOUCH)) {
            event.setCancelled(true);
            player.sendMessage(Component.text("You need Silk Touch to mine stacked spawners!", NamedTextColor.RED));
            return;
        }

        event.setDropItems(false);
        event.setExpToDrop(0);

        // Give accumulated XP and loot before breaking
        int xp = spawner.claimXp();
        if (xp > 0) {
            player.giveExp(xp);
        }
        for (Map.Entry<Material, Integer> entry : spawner.getStoredLoot().entrySet()) {
            int rem = entry.getValue();
            while (rem > 0) {
                int count = Math.min(rem, entry.getKey().getMaxStackSize());
                block.getWorld().dropItemNaturally(block.getLocation(), new ItemStack(entry.getKey(), count));
                rem -= count;
            }
        }

        // Drop stacked spawner item
        ItemStack dropItem = plugin.getSpawnerManager().createSpawnerItem(spawner.getType(), spawner.getAmount());
        block.getWorld().dropItemNaturally(block.getLocation(), dropItem);

        plugin.getSpawnerManager().removeSpawner(block.getLocation());
        player.sendMessage(Component.text("Mined " + spawner.getAmount() + "x " + spawner.getType().getDisplayName() + " Spawner!", NamedTextColor.YELLOW));
    }
}
