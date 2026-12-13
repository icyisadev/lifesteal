package com.icy.lifesteal.command;

import com.icy.lifesteal.LifestealPlugin;
import com.icy.lifesteal.item.CustomItems;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /lifesteal give <player> heart <amount>   lifesteal.admin
 * /lifesteal set <player> <amount>          lifesteal.admin
 * /lifesteal revive <player>                lifesteal.admin
 * /lifesteal hearts [player]                (others: lifesteal.admin)
 * /lifesteal reload                         lifesteal.admin
 * /lifesteal withdraw <amount>              lifesteal.withdraw
 */
public final class LifestealCommand implements CommandExecutor, TabCompleter {

    private final LifestealPlugin plugin;

    public LifestealCommand(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            help(sender, label);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "withdraw" -> WithdrawCommand.withdraw(plugin, sender, args.length > 1 ? args[1] : "1");
            case "hearts" -> hearts(sender, args);
            case "give" -> {
                if (admin(sender)) give(sender, args, label);
            }
            case "set" -> {
                if (admin(sender)) set(sender, args, label);
            }
            case "revive" -> {
                if (admin(sender)) revive(sender, args, label);
            }
            case "reload" -> {
                if (admin(sender)) {
                    plugin.reloadAll();
                    plugin.send(sender, "reloaded");
                }
            }
            default -> help(sender, label);
        }
        return true;
    }

    private boolean admin(CommandSender sender) {
        if (sender.hasPermission("lifesteal.admin")) return true;
        plugin.send(sender, "no-permission");
        return false;
    }

    private void help(CommandSender sender, String label) {
        List<String> lines = new ArrayList<>();
        lines.add("&#FF4545&lLIFESTEAL &8- &fCommands");
        if (sender.hasPermission("lifesteal.withdraw")) lines.add("&c/withdraw <amount> &8- &fWithdraw hearts");
        lines.add("&c/" + label + " hearts &8- &fSee your hearts");
        if (sender.hasPermission("lifesteal.admin")) {
            lines.add("&c/" + label + " give <player> <heart|revive_beacon> <amount>");
            lines.add("&c/" + label + " set <player> <amount>");
            lines.add("&c/" + label + " revive <player>");
            lines.add("&c/" + label + " hearts <player>");
            lines.add("&c/" + label + " reload");
        }
        lines.forEach(l -> sender.sendMessage(com.icy.lifesteal.util.Text.color(l)));
    }

    private void usage(CommandSender sender, String text) {
        sender.sendMessage(com.icy.lifesteal.util.Text.color(plugin.getConfig().getString("messages.prefix", "") + "&cUsage: " + text));
    }

    private void give(CommandSender sender, String[] args, String label) {
        if (args.length < 3) {
            usage(sender, "/" + label + " give <player> <heart|revive_beacon> [amount]");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.send(sender, "player-not-found", "%player%", args[1]);
            return;
        }
        String itemId = args[2].toLowerCase(Locale.ROOT);
        if (!CustomItems.IDS.contains(itemId)) {
            plugin.send(sender, "give-unknown-item", "%item%", args[2]);
            return;
        }
        int amount = 1;
        if (args.length > 3) {
            Integer parsed = parse(sender, args[3]);
            if (parsed == null) return;
            amount = parsed;
        }
        if (amount < 1) {
            plugin.send(sender, "invalid-number", "%input%", args[3]);
            return;
        }
        WithdrawCommand.giveItems(plugin, target, itemId, amount);
        plugin.send(sender, "give-success", "%amount%", amount, "%item%", itemId, "%player%", target.getName());
    }

    private void set(CommandSender sender, String[] args, String label) {
        if (args.length < 3) {
            usage(sender, "/" + label + " set <player> <amount>");
            return;
        }
        OfflinePlayer target = findPlayer(args[1]);
        if (target == null) {
            plugin.send(sender, "player-not-found", "%player%", args[1]);
            return;
        }
        Integer amount = parse(sender, args[2]);
        if (amount == null) return;
        if (amount < 1) {
            plugin.send(sender, "invalid-number", "%input%", args[2]);
            return;
        }
        // Setting hearts on a deathbanned player also lifts the ban
        if (plugin.store().isBanned(target.getUniqueId())) plugin.hearts().revive(target.getUniqueId());
        String name = target.getName() != null ? target.getName() : args[1];
        plugin.hearts().setHearts(target.getUniqueId(), name, amount);
        plugin.send(sender, "set-success", "%player%", name, "%hearts%", amount);
    }

    private void revive(CommandSender sender, String[] args, String label) {
        if (args.length < 2) {
            usage(sender, "/" + label + " revive <player>");
            return;
        }
        OfflinePlayer target = findPlayer(args[1]);
        String name = target != null && target.getName() != null ? target.getName() : args[1];
        if (target == null || !plugin.hearts().revive(target.getUniqueId())) {
            plugin.send(sender, "revive-not-banned", "%player%", name);
            return;
        }
        plugin.send(sender, "revive-success", "%player%", name, "%hearts%", plugin.reviveHearts());
    }

    private void hearts(CommandSender sender, String[] args) {
        if (args.length > 1) {
            if (!admin(sender)) return;
            OfflinePlayer target = findPlayer(args[1]);
            if (target == null) {
                plugin.send(sender, "player-not-found", "%player%", args[1]);
                return;
            }
            String name = target.getName() != null ? target.getName() : args[1];
            plugin.send(sender, "hearts-other", "%player%", name, "%hearts%", plugin.hearts().getHearts(target.getUniqueId()));
            return;
        }
        if (!(sender instanceof Player player)) {
            plugin.send(sender, "players-only");
            return;
        }
        plugin.send(player, "hearts-self", "%hearts%", plugin.hearts().getHearts(player.getUniqueId()));
    }

    /** Online player, or an offline player who has joined before. */
    private OfflinePlayer findPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        if (cached != null && (cached.hasPlayedBefore() || plugin.store().has(cached.getUniqueId()))) return cached;
        return null;
    }

    private Integer parse(CommandSender sender, String input) {
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            plugin.send(sender, "invalid-number", "%input%", input);
            return null;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        boolean admin = sender.hasPermission("lifesteal.admin");

        if (args.length == 1) {
            options.add("hearts");
            if (sender.hasPermission("lifesteal.withdraw")) options.add("withdraw");
            if (admin) options.addAll(List.of("give", "set", "revive", "reload"));
        } else if (admin && args.length == 2 && List.of("give", "set", "revive", "hearts").contains(args[0].toLowerCase(Locale.ROOT))) {
            Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
        } else if (admin && args.length == 3 && args[0].equalsIgnoreCase("give")) {
            options.addAll(CustomItems.IDS);
        } else if (admin && args.length == 4 && args[0].equalsIgnoreCase("give")) {
            options.add("1");
        }

        String current = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(o -> !o.toLowerCase(Locale.ROOT).startsWith(current));
        return options;
    }
}
