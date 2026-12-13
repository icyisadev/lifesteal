package com.icy.lifesteal;

import com.icy.lifesteal.item.CustomItems;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Loads craft.yml and registers the heart / revive beacon recipes. */
public final class RecipeManager {

    private final LifestealPlugin plugin;
    private final List<NamespacedKey> registered = new ArrayList<>();

    public RecipeManager(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        unregister();

        File file = new File(plugin.getDataFolder(), "craft.yml");
        if (!file.exists()) plugin.saveResource("craft.yml", false);

        if (!plugin.getConfig().getBoolean("craftables")) {
            plugin.getLogger().info("craftables is false - heart and revive beacon recipes are disabled.");
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        register(yaml, CustomItems.HEART);
        register(yaml, CustomItems.REVIVE_BEACON);

        Bukkit.getOnlinePlayers().forEach(this::discover);
    }

    private void register(YamlConfiguration yaml, String id) {
        ConfigurationSection section = yaml.getConfigurationSection(id.replace('_', '-'));
        if (section == null || !section.getBoolean("enabled", true)) return;

        List<String> shape = section.getStringList("shape");
        ConfigurationSection ingredients = section.getConfigurationSection("ingredients");
        if (shape.isEmpty() || shape.size() > 3 || ingredients == null) {
            plugin.getLogger().warning("craft.yml: '" + id + "' needs a shape (1-3 rows) and ingredients.");
            return;
        }
        for (String row : shape) {
            if (row.length() > 3 || row.length() != shape.get(0).length()) {
                plugin.getLogger().warning("craft.yml: '" + id + "' rows must all be the same length (max 3).");
                return;
            }
        }

        ItemStack result = plugin.items().create(id, Math.max(1, section.getInt("amount", 1)));
        NamespacedKey key = new NamespacedKey(plugin, id + "_recipe");
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(shape.toArray(new String[0]));

        for (String symbol : ingredients.getKeys(false)) {
            if (symbol.length() != 1) {
                plugin.getLogger().warning("craft.yml: '" + id + "' ingredient key '" + symbol + "' must be one character.");
                return;
            }
            Material material = Material.matchMaterial(ingredients.getString(symbol, ""));
            if (material == null) {
                plugin.getLogger().warning("craft.yml: '" + id + "' has unknown material '" + ingredients.getString(symbol) + "'.");
                return;
            }
            String joined = String.join("", shape);
            if (joined.indexOf(symbol.charAt(0)) >= 0) recipe.setIngredient(symbol.charAt(0), material);
        }

        if (Bukkit.addRecipe(recipe)) registered.add(key);
    }

    public void unregister() {
        for (NamespacedKey key : registered) Bukkit.removeRecipe(key);
        registered.clear();
    }

    /** Shows the recipes in the player's recipe book. */
    public void discover(Player player) {
        for (NamespacedKey key : registered) player.discoverRecipe(key);
    }

    public boolean isOurs(NamespacedKey key) {
        return registered.contains(key);
    }
}
