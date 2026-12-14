package pl.berrysmp.berryamethyst;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;

public final class BerryAmethystPlugin extends JavaPlugin {
    private AmethystItems items;
    private AmethystListener listener;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        items = new AmethystItems(this);
        listener = new AmethystListener(this, items);

        getServer().getPluginManager().registerEvents(listener, this);

        AmethystCommand commandHandler = new AmethystCommand(this, items);
        String[] commands = {"berryamethyst", "amethysttool", "shardpotion"};
        for (String name : commands) {
            if (getCommand(name) == null) {
                getLogger().severe("Missing command in plugin.yml: " + name);
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
            getCommand(name).setExecutor(commandHandler);
            getCommand(name).setTabCompleter(commandHandler);
        }

        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : getServer().getOnlinePlayers()) {
                listener.removeExpired(player);
            }
        }, 20L, 20L);

        // Subtle purple/magenta aura while the custom pickaxe is held.
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : getServer().getOnlinePlayers()) {
                listener.spawnPickaxeAura(player);
            }
        }, 5L, 5L);

        getLogger().info("BerryAmethyst 1.0.0 enabled.");
    }

    public String message(String key) {
        String prefix = getConfig().getString("messages.prefix", "&8[&dBerryAmethyst&8] ");
        String body = getConfig().getString("messages." + key, "&cMissing message: " + key);
        return color(prefix + body);
    }

    public String message(String key, Map<String, String> placeholders) {
        String text = message(key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            text = text.replace("{" + entry.getKey() + "}", entry.getValue() == null ? "" : entry.getValue());
        }
        return text;
    }

    public String color(String input) {
        String text = input == null ? "" : input;
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("&#([A-Fa-f0-9]{6})").matcher(text);
        StringBuffer out = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            String replacement = "§x§" + hex.charAt(0) + "§" + hex.charAt(1) + "§"
                    + hex.charAt(2) + "§" + hex.charAt(3) + "§" + hex.charAt(4)
                    + "§" + hex.charAt(5);
            matcher.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return ChatColor.translateAlternateColorCodes('&', out.toString());
    }
}
