package com.icy.lifesteal.gui;

import com.icy.lifesteal.LifestealPlugin;
import com.icy.lifesteal.util.Durations;
import com.icy.lifesteal.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Revive beacon GUI: one head per deathbanned player, click to revive. */
public final class ReviveMenu implements InventoryHolder {

    public static final int PER_PAGE = 45;
    public static final int PREV_SLOT = 45;
    public static final int NEXT_SLOT = 53;

    private final LifestealPlugin plugin;
    private final int page;
    private final Map<Integer, UUID> slots = new HashMap<>();
    private final Inventory inventory;
    private final boolean hasNext;

    public ReviveMenu(LifestealPlugin plugin, List<UUID> banned, int page) {
        this.plugin = plugin;
        int pages = Math.max(1, (banned.size() + PER_PAGE - 1) / PER_PAGE);
        this.page = Math.max(0, Math.min(page, pages - 1));
        this.hasNext = this.page < pages - 1;

        String title = "&#60DFFF&lREVIVE BEACON" + (pages > 1 ? " &8(" + (this.page + 1) + "/" + pages + ")" : "");
        this.inventory = Bukkit.createInventory(this, 54, Text.color(title));

        int start = this.page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < banned.size(); i++) {
            UUID uuid = banned.get(start + i);
            inventory.setItem(i, head(uuid));
            slots.put(i, uuid);
        }

        ItemStack filler = button(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int s = 45; s < 54; s++) inventory.setItem(s, filler);
        if (this.page > 0) inventory.setItem(PREV_SLOT, button(Material.ARROW, "&f« Previous page"));
        if (hasNext) inventory.setItem(NEXT_SLOT, button(Material.ARROW, "&fNext page »"));
    }

    private ItemStack head(UUID uuid) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD, 1);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        meta.setOwningPlayer(Bukkit.getOfflinePlayer(uuid));
        meta.displayName(Text.item("&c" + plugin.store().getName(uuid)));

        long until = plugin.store().getBannedUntil(uuid);
        String left = until == Durations.PERMANENT ? "permanent"
                : Durations.format(Math.max(1000, until - System.currentTimeMillis()));
        List<Component> lore = new ArrayList<>();
        lore.add(Text.item("&fDeathban left: &c" + left));
        lore.add(Text.item(""));
        lore.add(Text.item("&#60DFFFClick to revive &f(" + plugin.reviveHearts() + " hearts)"));
        meta.lore(lore);
        head.setItemMeta(meta);
        return head;
    }

    private static ItemStack button(Material material, String name) {
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Text.item(name));
        item.setItemMeta(meta);
        return item;
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public UUID target(int slot) {
        return slots.get(slot);
    }

    public int page() {
        return page;
    }

    public boolean hasNext() {
        return hasNext;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
