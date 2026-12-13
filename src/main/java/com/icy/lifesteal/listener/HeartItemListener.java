package com.icy.lifesteal.listener;

import com.icy.lifesteal.LifestealPlugin;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class HeartItemListener implements Listener {

    private final LifestealPlugin plugin;
    // stops main hand + off hand both firing on one click
    private final Map<UUID, Long> lastUse = new HashMap<>();

    public HeartItemListener(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (!plugin.items().isHeart(item)) return;

        // Never let the heart act like normal red dye (dyeing signs etc.)
        event.setCancelled(true);

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        EquipmentSlot hand = event.getHand();
        if (hand == null) return;

        Player player = event.getPlayer();
        long now = System.currentTimeMillis();
        Long last = lastUse.get(player.getUniqueId());
        if (last != null && now - last < 250) return;
        lastUse.put(player.getUniqueId(), now);

        if (!player.hasPermission("lifesteal.use")) {
            plugin.send(player, "no-permission");
            return;
        }

        int hearts = plugin.hearts().getHearts(player.getUniqueId());
        int max = plugin.maxHearts();
        if (hearts >= max) {
            plugin.send(player, "heart-max", "%max%", max);
            return;
        }

        // Take one heart item out of the hand that used it
        ItemStack held = player.getInventory().getItem(hand);
        if (!plugin.items().isHeart(held)) return;
        if (held.getAmount() <= 1) {
            player.getInventory().setItem(hand, null);
        } else {
            held.setAmount(held.getAmount() - 1);
            player.getInventory().setItem(hand, held);
        }

        int newHearts = hearts + 1;
        plugin.hearts().setHearts(player.getUniqueId(), player.getName(), newHearts);

        // Fill the new heart
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr != null) player.setHealth(Math.min(attr.getValue(), player.getHealth() + 2.0));

        // Totem pop + sound + hearts, sent ONLY to this player (nobody nearby sees/hears it)
        player.sendEntityEffect(EntityEffect.TOTEM_RESURRECT, player);
        Location loc = player.getLocation().add(0, 1, 0);
        player.spawnParticle(Particle.HEART, loc, 12, 0.5, 0.6, 0.5, 0.0);

        plugin.send(player, "heart-used", "%hearts%", newHearts);
    }

    /** Stop hearts being used to dye sheep/wolf collars. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        ItemStack held = event.getPlayer().getInventory().getItem(event.getHand());
        if (plugin.items().isHeart(held)) event.setCancelled(true);
    }

    /** Stop hearts / revive beacons being used as crafting ingredients (e.g. heart -> red dye). */
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        for (ItemStack stack : event.getInventory().getMatrix()) {
            if (plugin.items().idOf(stack) != null) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }
}
