package com.icy.lifesteal;

import com.icy.lifesteal.data.HeartStore;
import com.icy.lifesteal.util.Durations;
import com.icy.lifesteal.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Hearts, max-health and deathbans. */
public final class HeartManager {

    private final LifestealPlugin plugin;
    private final HeartStore store;

    public HeartManager(LifestealPlugin plugin, HeartStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    public int getHearts(UUID uuid) {
        return store.getHearts(uuid);
    }

    /** Sets hearts in storage and, if they're online, on their health bar. */
    public void setHearts(UUID uuid, String name, int hearts) {
        store.setHearts(uuid, name, hearts);
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) apply(online);
    }

    /** Pushes the stored heart count onto the player's max health. */
    public void apply(Player player) {
        UUID uuid = player.getUniqueId();
        if (!store.has(uuid)) store.setHearts(uuid, player.getName(), plugin.startHearts());

        int hearts = Math.max(1, store.getHearts(uuid));
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr == null) return;

        double max = hearts * 2.0;
        attr.setBaseValue(max);
        double effectiveMax = attr.getValue();
        if (player.getHealth() > effectiveMax) player.setHealth(effectiveMax);
    }

    /** Called when a player drops to 0 hearts. Bans them and kicks them next tick. */
    public void eliminate(Player player) {
        long duration = deathbanDuration(player);
        long until = duration == Durations.PERMANENT ? Durations.PERMANENT : System.currentTimeMillis() + duration;
        store.ban(player.getUniqueId(), player.getName(), until);

        String pretty = Durations.format(duration);
        Component broadcast = Text.color(plugin.getConfig().getString("messages.prefix", "")
                + LifestealPlugin.format(plugin.rawMessage("eliminated-broadcast"),
                "%player%", player.getName(), "%duration%", pretty));
        Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(broadcast));
        Bukkit.getConsoleSender().sendMessage(broadcast);

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) player.kick(banScreen(player.getUniqueId()));
        });
    }

    /** First deathban entry the player has lifesteal.deathban.<name> for, else "default". */
    public long deathbanDuration(Player player) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("deathban");
        long fallback = 86_400_000L; // 24h
        if (section == null) return fallback;

        for (String rank : section.getKeys(false)) {
            if (rank.equalsIgnoreCase("default")) continue;
            if (player.hasPermission("lifesteal.deathban." + rank.toLowerCase())) {
                return Durations.parse(section.getString(rank), fallback);
            }
        }
        return Durations.parse(section.getString("default"), fallback);
    }

    /**
     * Checks a player's deathban when they try to join. If it has run out, they're
     * revived with revive-hearts and allowed in. Returns true if they're still banned.
     */
    public boolean checkBan(UUID uuid) {
        if (!store.isBanned(uuid)) return false;
        long until = store.getBannedUntil(uuid);
        if (until != Durations.PERMANENT && System.currentTimeMillis() >= until) {
            store.revive(uuid, plugin.reviveHearts());
            return false;
        }
        return true;
    }

    public boolean revive(UUID uuid) {
        if (!store.isBanned(uuid)) return false;
        store.revive(uuid, plugin.reviveHearts());
        return true;
    }

    public Component banScreen(UUID uuid) {
        long until = store.getBannedUntil(uuid);
        if (until == Durations.PERMANENT) {
            return Text.color(plugin.rawMessage("ban-screen-permanent"));
        }
        long remaining = Math.max(1000, until - System.currentTimeMillis());
        return Text.color(LifestealPlugin.format(plugin.rawMessage("ban-screen"),
                "%remaining%", Durations.format(remaining),
                "%revive%", plugin.reviveHearts()));
    }
}
