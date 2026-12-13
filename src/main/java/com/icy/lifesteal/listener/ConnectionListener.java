package com.icy.lifesteal.listener;

import com.icy.lifesteal.LifestealPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;

public final class ConnectionListener implements Listener {

    private final LifestealPlugin plugin;

    public ConnectionListener(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (plugin.hearts().checkBan(event.getUniqueId())) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, plugin.hearts().banScreen(event.getUniqueId()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.hearts().apply(event.getPlayer());
        plugin.recipes().discover(event.getPlayer());
    }
}
