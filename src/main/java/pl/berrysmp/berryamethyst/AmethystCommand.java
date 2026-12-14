package pl.berrysmp.berryamethyst;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class AmethystCommand implements CommandExecutor, TabCompleter {
    private final BerryAmethystPlugin plugin;
    private final AmethystItems items;

    public AmethystCommand(BerryAmethystPlugin plugin, AmethystItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String commandName = command.getName().toLowerCase(Locale.ROOT);

        if (commandName.equals("berryamethyst")) {
            for (String line : plugin.getConfig().getStringList("messages.help")) {
                sender.sendMessage(plugin.color(line));
            }
            return true;
        }

        if (commandName.equals("amethysttool") && args.length > 0
                && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("berryamethyst.reload")
                    && !sender.hasPermission("berryamethyst.admin")) {
                sender.sendMessage(plugin.message("no-permission"));
                return true;
            }
            plugin.reloadConfig();
            sender.sendMessage(plugin.message("reload"));
            return true;
        }

        if (!sender.hasPermission("berryamethyst.give")
                && !sender.hasPermission("berryamethyst.admin")) {
            sender.sendMessage(plugin.message("no-permission"));
            return true;
        }

        if (commandName.equals("amethysttool")) {
            if (args.length < 3 || !args[0].equalsIgnoreCase("give")) {
                sender.sendMessage(plugin.message("usage", Map.of(
                        "usage", "/amethysttool give <gracz> <pickaxe|chopper> [czas]")));
                return true;
            }
            String type = args[2].toLowerCase(Locale.ROOT);
            if (!type.equals(AmethystItems.PICKAXE) && !type.equals(AmethystItems.CHOPPER)) {
                sender.sendMessage(plugin.message("unknown-item"));
                return true;
            }
            give(sender, args[1], type, args.length >= 4 ? args[3] : null);
            return true;
        }

        if (commandName.equals("shardpotion")) {
            if (args.length < 2 || !args[0].equalsIgnoreCase("give")) {
                sender.sendMessage(plugin.message("usage", Map.of(
                        "usage", "/shardpotion give <gracz> [czas]")));
                return true;
            }
            give(sender, args[1], AmethystItems.SHARD_POTION, args.length >= 3 ? args[2] : null);
            return true;
        }

        return true;
    }

    private void give(CommandSender sender, String targetName, String type, String durationText) {
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            sender.sendMessage(plugin.message("player-not-found", Map.of("player", targetName)));
            return;
        }

        long expiresAt;
        try {
            expiresAt = parseExpiry(durationText);
        } catch (IllegalArgumentException exception) {
            sender.sendMessage(plugin.message("invalid-duration"));
            return;
        }

        ItemStack item = items.create(type, expiresAt);
        Map<Integer, ItemStack> leftovers = target.getInventory().addItem(item);
        if (!leftovers.isEmpty()) {
            sender.sendMessage(plugin.message("inventory-full"));
            return;
        }

        String duration = expiresAt == 0L ? "Nigdy" : formatDuration(expiresAt - System.currentTimeMillis());
        sender.sendMessage(plugin.message("given", Map.of(
                "item", getDisplayName(item), "player", target.getName(), "duration", duration)));
    }

    private long parseExpiry(String input) {
        if (input == null || input.isBlank()) {
            long seconds = plugin.getConfig().getLong("settings.default-item-lifetime-seconds", 86_400L);
            return seconds <= 0 ? 0L : Math.addExact(System.currentTimeMillis(), Math.multiplyExact(seconds, 1000L));
        }
        if (input.equals("0")) return 0L;
        return Math.addExact(System.currentTimeMillis(), DurationParser.parseMillis(input));
    }

    private String getDisplayName(ItemStack item) {
        if (!item.hasItemMeta() || item.getItemMeta().getDisplayName().isBlank()) return item.getType().name();
        return ChatColor.stripColor(item.getItemMeta().getDisplayName());
    }

    private String formatDuration(long millis) {
        long seconds = Math.max(0L, millis / 1000L);
        long days = seconds / 86_400L;
        long hours = (seconds % 86_400L) / 3_600L;
        long minutes = (seconds % 3_600L) / 60L;
        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + minutes + "m";
        return Math.max(1L, minutes) + "m";
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equalsIgnoreCase("amethysttool")) {
            if (args.length == 1) return filter(List.of("give", "reload"), args[0]);
            if (args.length == 2 && args[0].equalsIgnoreCase("give")) return onlinePlayers(args[1]);
            if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
                return filter(List.of("pickaxe", "chopper"), args[2]);
            }
        }
        if (command.getName().equalsIgnoreCase("shardpotion")) {
            if (args.length == 1) return filter(List.of("give"), args[0]);
            if (args.length == 2 && args[0].equalsIgnoreCase("give")) return onlinePlayers(args[1]);
        }
        return List.of();
    }

    private List<String> onlinePlayers(String partial) {
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().toLowerCase(Locale.ROOT).startsWith(partial.toLowerCase(Locale.ROOT))) {
                names.add(player.getName());
            }
        }
        return names;
    }

    private List<String> filter(List<String> values, String prefix) {
        return values.stream().filter(value -> value.toLowerCase(Locale.ROOT)
                .startsWith(prefix.toLowerCase(Locale.ROOT))).toList();
    }
}
