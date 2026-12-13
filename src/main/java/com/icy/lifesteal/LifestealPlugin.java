package com.icy.lifesteal;

import com.icy.lifesteal.command.LifestealCommand;
import com.icy.lifesteal.command.WithdrawCommand;
import com.icy.lifesteal.data.HeartStore;
import com.icy.lifesteal.listener.ConnectionListener;
import com.icy.lifesteal.listener.DeathListener;
import com.icy.lifesteal.item.CustomItems;
import com.icy.lifesteal.listener.HeartItemListener;
import com.icy.lifesteal.listener.ReviveBeaconListener;
import com.icy.lifesteal.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class LifestealPlugin extends JavaPlugin {

    private static final String[] BANNER = {
            "#FF0000.____    ._________________________ _______________________________   _____  #FF0000.____     ",
            "#FF0000|    |   |   \\_   _____/\\_   _____//   _____/\\__    ___/\\_   _____/  /  _  \\ |    |    ",
            "#FF0000|    |   |   ||    __)   |    __)_ \\_____  \\   |    |    |    __)_  /  /_\\  \\|    |    ",
            "#FF0000|    |___|   ||     \\    |        \\/        \\  |    |    |        \\/    |    \\    |___ ",
            "#FF0000|_______ \\___|\\___  /   /_______  /_______  /  |____|   /_______  /\\____|__  /_______ \\",
            "#FF0000        \\/        \\/            \\/        \\/                    \\/         \\/        \\/"
    };

    private HeartStore store;
    private CustomItems items;
    private RecipeManager recipes;
    private HeartManager hearts;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        store = new HeartStore(this);
        items = new CustomItems(this);
        hearts = new HeartManager(this, store);

        Bukkit.getPluginManager().registerEvents(new ConnectionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new DeathListener(this), this);
        Bukkit.getPluginManager().registerEvents(new HeartItemListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ReviveBeaconListener(this), this);

        recipes = new RecipeManager(this);
        recipes.load();

        LifestealCommand lifesteal = new LifestealCommand(this);
        PluginCommand lsCmd = getCommand("lifesteal");
        if (lsCmd != null) {
            lsCmd.setExecutor(lifesteal);
            lsCmd.setTabCompleter(lifesteal);
        }
        WithdrawCommand withdraw = new WithdrawCommand(this);
        PluginCommand wdCmd = getCommand("withdraw");
        if (wdCmd != null) {
            wdCmd.setExecutor(withdraw);
            wdCmd.setTabCompleter(withdraw);
        }

        // Re-apply hearts to anyone online (e.g. after /reload)
        Bukkit.getOnlinePlayers().forEach(hearts::apply);

        String rawMode = getConfig().getString("mode", "normal");
        if (!rawMode.equalsIgnoreCase(mode())) getLogger().warning("Unknown mode '" + rawMode + "' in config.yml - using normal.");

        banner(true);
    }

    @Override
    public void onDisable() {
        if (recipes != null) recipes.unregister();
        if (store != null) store.save();
        banner(false);
    }

    private void banner(boolean enabled) {
        CommandSender console = Bukkit.getConsoleSender();
        for (String line : BANNER) console.sendMessage(Text.color(line));
        console.sendMessage(Text.color("&fVersion: #FF0000" + getDescription().getVersion() + " &8| &fAuthor: #FF0000Icy"));
        console.sendMessage(Text.color("&fPlugin has " + (enabled ? "&aenabled" : "&cdisabled")));
    }

    // ---- config shortcuts ----

    public int startHearts() {
        return Math.max(1, getConfig().getInt("start-hearts", 10));
    }

    public int maxHearts() {
        return Math.max(1, getConfig().getInt("max-hearts", 20));
    }

    public int reviveHearts() {
        return Math.max(1, getConfig().getInt("revive-hearts", 5));
    }

    /** "easy", "normal" or "hard" (anything else counts as normal). */
    public String mode() {
        String mode = getConfig().getString("mode", "normal").toLowerCase(java.util.Locale.ROOT);
        return switch (mode) {
            case "easy", "hard" -> mode;
            default -> "normal";
        };
    }

    public boolean withdrawEnabled() {
        return getConfig().getBoolean("withdraw.enabled", true);
    }

    public String rawMessage(String key) {
        String msg = getConfig().getString("messages." + key); // falls back to the jar's config.yml
        return msg != null ? msg : "&cMissing message: " + key;
    }

    /** Sends a prefixed message. Replacements are pairs: "%player%", "Icy", ... */
    public void send(CommandSender to, String key, Object... replacements) {
        to.sendMessage(Text.color(getConfig().getString("messages.prefix", "") + format(rawMessage(key), replacements)));
    }

    public static String format(String message, Object... replacements) {
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            message = message.replace(String.valueOf(replacements[i]), String.valueOf(replacements[i + 1]));
        }
        return message;
    }

    public HeartStore store() {
        return store;
    }

    public CustomItems items() {
        return items;
    }

    public RecipeManager recipes() {
        return recipes;
    }

    /** Reloads config.yml + craft.yml and re-applies hearts. */
    public void reloadAll() {
        reloadConfig();
        recipes.load();
        Bukkit.getOnlinePlayers().forEach(hearts::apply);
    }

    public HeartManager hearts() {
        return hearts;
    }
}
