package com.icy.lifesteal.listener;

import com.icy.lifesteal.LifestealPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * How many hearts a death costs depends on "mode" in config.yml:
 *   easy   - only deaths to a player cost 1 heart; everything else costs nothing
 *   normal - every death costs 1 heart
 *   hard   - every death costs 2 hearts; fall damage, the Ender Dragon and the Wither cost 3
 * One heart item drops for every heart actually lost. Hitting 0 hearts = deathban.
 */
public final class DeathListener implements Listener {

    private final LifestealPlugin plugin;

    public DeathListener(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        int current = plugin.hearts().getHearts(player.getUniqueId());
        int lost = Math.min(current, heartsLost(event));
        if (lost <= 0) return;

        int newHearts = current - lost;
        Location loc = player.getLocation();
        for (int i = 0; i < lost; i++) {
            loc.getWorld().dropItemNaturally(loc, plugin.items().heart(1));
        }

        if (newHearts <= 0) {
            plugin.hearts().eliminate(player);
            return;
        }

        plugin.hearts().setHearts(player.getUniqueId(), player.getName(), newHearts);
        plugin.send(player, "heart-lost", "%lost%", lost, "%hearts%", newHearts);
    }

    private int heartsLost(PlayerDeathEvent event) {
        Player player = event.getEntity();
        return switch (plugin.mode()) {
            case "easy" -> player.getKiller() != null ? 1 : 0;
            case "hard" -> isBrutalDeath(event) ? 3 : 2;
            default -> 1;
        };
    }

    /** Fall damage, or anything from the Ender Dragon or the Wither (incl. breath, skulls, wither effect). */
    private boolean isBrutalDeath(PlayerDeathEvent event) {
        DamageSource source = event.getDamageSource();
        DamageType type = source.getDamageType();
        if (DamageType.FALL.equals(type) || DamageType.DRAGON_BREATH.equals(type)
                || DamageType.WITHER.equals(type) || DamageType.WITHER_SKULL.equals(type)) {
            return true;
        }
        return isBoss(source.getCausingEntity()) || isBoss(source.getDirectEntity());
    }

    private static boolean isBoss(Entity entity) {
        if (entity == null) return false;
        EntityType type = entity.getType();
        return type == EntityType.ENDER_DRAGON || type == EntityType.WITHER || type == EntityType.WITHER_SKULL;
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        // Next tick so the new max health sticks after respawn
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) plugin.hearts().apply(player);
        });
    }
}
