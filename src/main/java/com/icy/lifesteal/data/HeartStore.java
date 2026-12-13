package com.icy.lifesteal.data;

import com.icy.lifesteal.LifestealPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Stores hearts and deathbans in plugins/lifesteal/data.yml.
 *
 * players.<uuid>.hearts        current hearts (0 while deathbanned)
 * players.<uuid>.banned-until  epoch millis, -1 = permanent, missing = not banned
 * players.<uuid>.name          last known name (for reference only)
 */
public final class HeartStore {

    private final LifestealPlugin plugin;
    private final File file;
    private YamlConfiguration yaml;

    public HeartStore(LifestealPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    private String path(UUID uuid, String key) {
        return "players." + uuid + "." + key;
    }

    public boolean has(UUID uuid) {
        return yaml.contains(path(uuid, "hearts"));
    }

    public int getHearts(UUID uuid) {
        return yaml.getInt(path(uuid, "hearts"), plugin.startHearts());
    }

    public void setHearts(UUID uuid, String name, int hearts) {
        yaml.set(path(uuid, "hearts"), hearts);
        if (name != null) yaml.set(path(uuid, "name"), name);
        save();
    }

    public boolean isBanned(UUID uuid) {
        return yaml.contains(path(uuid, "banned-until"));
    }

    /** Epoch millis, or -1 for permanent. Only meaningful when {@link #isBanned}. */
    public long getBannedUntil(UUID uuid) {
        return yaml.getLong(path(uuid, "banned-until"), 0L);
    }

    public void ban(UUID uuid, String name, long until) {
        yaml.set(path(uuid, "hearts"), 0);
        yaml.set(path(uuid, "banned-until"), until);
        if (name != null) yaml.set(path(uuid, "name"), name);
        save();
    }

    /** Clears the deathban and puts the player back on revive-hearts. */
    public void revive(UUID uuid, int hearts) {
        yaml.set(path(uuid, "banned-until"), null);
        yaml.set(path(uuid, "hearts"), hearts);
        save();
    }

    /** Everyone with a deathban entry (expired ones included - check with HeartManager#checkBan). */
    public List<UUID> bannedPlayers() {
        List<UUID> out = new ArrayList<>();
        ConfigurationSection players = yaml.getConfigurationSection("players");
        if (players == null) return out;
        for (String key : players.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                if (isBanned(uuid)) out.add(uuid);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return out;
    }

    public String getName(UUID uuid) {
        return yaml.getString(path(uuid, "name"), uuid.toString().substring(0, 8));
    }

    public void save() {
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save data.yml", e);
        }
    }
}
