package com.icy.lifesteal.listener;

import com.icy.lifesteal.LifestealPlugin;
import com.icy.lifesteal.gui.ReviveMenu;
import com.icy.lifesteal.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.List;
import java.util.UUID;

/** Right-click a revive beacon -> pick a deathbanned player -> they're unbanned. */
public final class ReviveBeaconListener implements Listener {

    private final LifestealPlugin plugin;

    public ReviveBeaconListener(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    /** It's a beacon item underneath - never let it be placed. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (plugin.items().isReviveBeacon(event.getItemInHand())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        if (!plugin.items().isReviveBeacon(event.getItem())) return;
        event.setCancelled(true);

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (!player.hasPermission("lifesteal.revivebeacon")) {
            plugin.send(player, "no-permission");
            return;
        }
        openMenu(player, 0);
    }

    private void openMenu(Player player, int page) {
        List<UUID> banned = plugin.store().bannedPlayers();
        banned.removeIf(uuid -> !plugin.hearts().checkBan(uuid)); // drops (and revives) expired bans
        if (banned.isEmpty()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof ReviveMenu) player.closeInventory();
            plugin.send(player, "revive-beacon-nobody");
            return;
        }
        new ReviveMenu(plugin, banned, page).open(player);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ReviveMenu menu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();
        // Opening/closing inventories inside a click event is unsafe - do it next tick
        if (slot == ReviveMenu.PREV_SLOT && menu.page() > 0) {
            Bukkit.getScheduler().runTask(plugin, () -> openMenu(player, menu.page() - 1));
            return;
        }
        if (slot == ReviveMenu.NEXT_SLOT && menu.hasNext()) {
            Bukkit.getScheduler().runTask(plugin, () -> openMenu(player, menu.page() + 1));
            return;
        }

        UUID target = menu.target(slot);
        if (target == null) return;
        Bukkit.getScheduler().runTask(plugin, player::closeInventory);

        if (!plugin.hearts().checkBan(target)) {
            plugin.send(player, "revive-beacon-not-banned", "%player%", plugin.store().getName(target));
            return;
        }
        if (!takeOneBeacon(player)) {
            plugin.send(player, "revive-beacon-missing");
            return;
        }

        plugin.hearts().revive(target);
        Component msg = Text.color(plugin.getConfig().getString("messages.prefix", "")
                + LifestealPlugin.format(plugin.rawMessage("revive-beacon-broadcast"),
                "%reviver%", player.getName(),
                "%player%", plugin.store().getName(target),
                "%hearts%", plugin.reviveHearts()));
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(msg));
        Bukkit.getConsoleSender().sendMessage(msg);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof ReviveMenu) event.setCancelled(true);
    }

    /** Removes one revive beacon from the player's inventory (hand first). */
    private boolean takeOneBeacon(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        int held = inv.getHeldItemSlot();
        if (consume(inv, contents, held)) return true;
        for (int i = 0; i < contents.length; i++) {
            if (consume(inv, contents, i)) return true;
        }
        return false;
    }

    private boolean consume(PlayerInventory inv, ItemStack[] contents, int slot) {
        if (slot < 0 || slot >= contents.length) return false;
        ItemStack stack = contents[slot];
        if (!plugin.items().isReviveBeacon(stack)) return false;
        if (stack.getAmount() <= 1) {
            inv.setItem(slot, null);
        } else {
            stack.setAmount(stack.getAmount() - 1);
            inv.setItem(slot, stack);
        }
        return true;
    }
}
