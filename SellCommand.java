package com.donutspawners.commands;

import com.donutspawners.DonutSpawners;
import com.donutspawners.models.SpawnerType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SellCommand implements CommandExecutor {
    private final DonutSpawners plugin;

    public SellCommand(DonutSpawners plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Admin give command support
        if (command.getName().equalsIgnoreCase("donutspawner")) {
            if (args.length == 4 && args[0].equalsIgnoreCase("give")) {
                Player target = Bukkit.getPlayer(args[1]);
                SpawnerType type = SpawnerType.fromString(args[2]);
                if (target == null || type == null) {
                    sender.sendMessage(Component.text("Invalid player or spawner type.", NamedTextColor.RED));
                    return true;
                }
                int amount = Integer.parseInt(args[3]);
                target.getInventory().addItem(plugin.getSpawnerManager().createSpawnerItem(type, amount));
                sender.sendMessage(Component.text("Gave " + amount + "x " + type.getDisplayName() + " Spawner to " + target.getName(), NamedTextColor.GREEN));
            }
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use /sell.");
            return true;
        }

        double value = plugin.getEconomyPriceManager().calculateInventoryValue(player);
        if (value <= 0) {
            player.sendMessage(Component.text("You don't have any sellable spawner drops in your inventory.", NamedTextColor.RED));
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("confirm")) {
            double sold = plugin.getEconomyPriceManager().sellInventoryLoot(player);
            player.sendMessage(Component.text("Sold all drops for $" + String.format("%.2f", sold) + "!", NamedTextColor.GREEN));
            return true;
        }

        // Show preview before selling
        player.sendMessage(Component.text("Estimated Sell Value: ", NamedTextColor.GRAY)
                .append(Component.text("$" + String.format("%.2f", value), NamedTextColor.GOLD)));
        player.sendMessage(Component.text("[Click here or type /sell confirm to sell]", NamedTextColor.GREEN)
                .decorate(TextDecoration.BOLD)
                .clickEvent(ClickEvent.runCommand("/sell confirm")));
        return true;
    }
              }
