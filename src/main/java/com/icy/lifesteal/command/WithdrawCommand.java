package com.icy.lifesteal.command;

import com.icy.lifesteal.LifestealPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** /withdraw [amount] - turns hearts into heart items. Must keep at least 1 heart. */
public final class WithdrawCommand implements CommandExecutor, TabCompleter {

    private final LifestealPlugin plugin;

    public WithdrawCommand(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        withdraw(plugin, sender, args.length > 0 ? args[0] : "1");
        return true;
    }

    static void withdraw(LifestealPlugin plugin, CommandSender sender, String input) {
        if (!(sender instanceof Player player)) {
            plugin.send(sender, "players-only");
            return;
        }
        if (!player.hasPermission("lifesteal.withdraw")) {
            plugin.send(player, "no-permission");
            return;
        }
        if (!plugin.withdrawEnabled()) {
            plugin.send(player, "withdraw-disabled");
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            plugin.send(player, "invalid-number", "%input%", input);
            return;
        }
        if (amount < 1) {
            plugin.send(player, "withdraw-usage");
            return;
        }

        int hearts = plugin.hearts().getHearts(player.getUniqueId());
        int maxWithdraw = hearts - 1;
        if (amount > maxWithdraw) {
            plugin.send(player, "withdraw-keep-one", "%max%", Math.max(0, maxWithdraw));
            return;
        }

        int newHearts = hearts - amount;
        plugin.hearts().setHearts(player.getUniqueId(), player.getName(), newHearts);
        giveHearts(plugin, player, amount);
        plugin.send(player, "withdraw-success", "%amount%", amount, "%hearts%", newHearts);
    }

    static void giveHearts(LifestealPlugin plugin, Player player, int amount) {
        giveItems(plugin, player, "heart", amount);
    }

    /** Gives custom items in stacks of 64, dropping anything that doesn't fit. */
    static void giveItems(LifestealPlugin plugin, Player player, String id, int amount) {
        int left = amount;
        while (left > 0) {
            int stack = Math.min(64, left);
            left -= stack;
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(plugin.items().create(id, stack));
            for (ItemStack rest : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), rest);
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) out.add("1");
        return out;
    }
}
