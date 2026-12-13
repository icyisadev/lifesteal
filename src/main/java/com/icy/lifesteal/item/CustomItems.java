package com.icy.lifesteal.item;

import com.icy.lifesteal.LifestealPlugin;
import com.icy.lifesteal.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The plugin's hard-coded items. Only the server address line comes from config.
 * Items are tagged with a PDC key so renamed vanilla items never count.
 */
public final class CustomItems {

    public static final String HEART = "heart";
    public static final String REVIVE_BEACON = "revive_beacon";
    public static final List<String> IDS = List.of(HEART, REVIVE_BEACON);

    private static final String HEART_NAME = "&#FF4545&lHEART";
    private static final String[] HEART_LORE = {
            "&8ʟɪғᴇsᴛᴇᴀʟ",
            "",
            "&fUse this item to gain a &cheart&f!",
            "&fHearts are &avalueable &fon this server!",
            "",
            "&e&n%address%"
    };

    private static final String BEACON_NAME = "&#60DFFF&lREVIVE BEACON";
    private static final String[] BEACON_LORE = {
            "&8ʟɪғᴇsᴛᴇᴀʟ",
            "",
            "&fLost a friend cause they're out of hearts?",
            "&fRevive them to get them on quicker!",
            "",
            "&e&n%address%"
    };

    private final LifestealPlugin plugin;
    private final NamespacedKey key;
    private final NamespacedKey legacyHeartKey; // hearts made by v1.0.0

    public CustomItems(LifestealPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "item");
        this.legacyHeartKey = new NamespacedKey(plugin, "heart");
    }

    public ItemStack heart(int amount) {
        return build(Material.RED_DYE, HEART, HEART_NAME, HEART_LORE, amount);
    }

    public ItemStack reviveBeacon(int amount) {
        return build(Material.BEACON, REVIVE_BEACON, BEACON_NAME, BEACON_LORE, amount);
    }

    /** By id ("heart" / "revive_beacon"), or null if unknown. */
    public ItemStack create(String id, int amount) {
        return switch (id.toLowerCase(Locale.ROOT)) {
            case HEART -> heart(amount);
            case REVIVE_BEACON -> reviveBeacon(amount);
            default -> null;
        };
    }

    public boolean isHeart(ItemStack item) {
        return HEART.equals(idOf(item));
    }

    public boolean isReviveBeacon(ItemStack item) {
        return REVIVE_BEACON.equals(idOf(item));
    }

    public String idOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(key, PersistentDataType.STRING);
        if (id == null && pdc.has(legacyHeartKey, PersistentDataType.BYTE)) return HEART;
        return id;
    }

    private ItemStack build(Material material, String id, String name, String[] loreLines, int amount) {
        ItemStack item = new ItemStack(material, Math.max(1, Math.min(64, amount)));
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Text.item(name));

        String address = plugin.getConfig().getString("server-address", "gaiasmp.lol");
        List<Component> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(Text.item(line.replace("%address%", address)));
        }
        meta.lore(lore);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }
}
