package pl.berrysmp.berryamethyst;

import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

public final class AmethystItems {
    public static final String PICKAXE = "pickaxe";
    public static final String CHOPPER = "chopper";
    public static final String SHARD_POTION = "shard_potion";

    private final BerryAmethystPlugin plugin;
    private final NamespacedKey typeKey;
    private final NamespacedKey expiryKey;

    public AmethystItems(BerryAmethystPlugin plugin) {
        this.plugin = plugin;
        this.typeKey = new NamespacedKey(plugin, "amethyst_item");
        this.expiryKey = new NamespacedKey(plugin, "expires_at");
    }

    public ItemStack create(String type, long expiresAt) {
        return switch (type.toLowerCase()) {
            case PICKAXE -> createTool(Material.NETHERITE_PICKAXE, "&#B57BFF&lAmethyst Pickaxe",
                    PICKAXE, expiresAt, "settings.pickaxe");
            case CHOPPER -> createTool(Material.NETHERITE_AXE, "&#B57BFF&lAmethyst Tree Chopper",
                    CHOPPER, expiresAt, "settings.tree-chopper");
            case SHARD_POTION -> createPotion(expiresAt);
            default -> throw new IllegalArgumentException("Unknown item type: " + type);
        };
    }

    private ItemStack createTool(Material material, String displayName, String itemType,
                                 long expiresAt, String configPath) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(color(displayName));
        meta.setUnbreakable(plugin.getConfig().getBoolean(configPath + ".unbreakable", true));

        if (itemType.equals(PICKAXE)) {
            addEnchant(meta, "efficiency", plugin.getConfig().getInt(configPath + ".efficiency", 5));
            addEnchant(meta, "unbreaking", plugin.getConfig().getInt(configPath + ".unbreaking", 3));
            addEnchant(meta, "fortune", plugin.getConfig().getInt(configPath + ".fortune", 3));
            addEnchant(meta, "mending", 1);
            meta.setLore(lore("&7Automatyczne kopanie 3x3", "&8Nie musisz trzymać SHIFT."));
        } else {
            addEnchant(meta, "efficiency", plugin.getConfig().getInt(configPath + ".efficiency", 5));
            addEnchant(meta, "unbreaking", plugin.getConfig().getInt(configPath + ".unbreaking", 3));
            addEnchant(meta, "mending", plugin.getConfig().getInt(configPath + ".mending", 1));
            meta.setLore(lore("&7Ścina połączone kłody drzewa", "&8Limit: "
                    + plugin.getConfig().getInt("settings.tree-chopper-max-logs", 250) + " kłód."));
        }

        applyTags(meta, itemType, expiresAt);
        appendLifetimeLore(meta, expiresAt);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createPotion(long expiresAt) {
        ItemStack item = new ItemStack(Material.POTION);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(color("&#B57BFF&lShard Potion"));
        int level = Math.max(1, plugin.getConfig().getInt("settings.shard-potion.haste-level", 2));
        int durationSeconds = Math.max(1, plugin.getConfig().getInt("settings.shard-potion.duration-seconds", 480));
        meta.addCustomEffect(new PotionEffect(PotionEffectType.HASTE,
                durationSeconds * 20, level - 1, true, true, true), true);
        meta.setColor(Color.fromRGB(181, 123, 255));
        meta.setLore(lore("&7Haste " + level + " na " + formatDuration(durationSeconds * 1000L)));
        applyTags(meta, SHARD_POTION, expiresAt);
        appendLifetimeLore(meta, expiresAt);
        item.setItemMeta(meta);
        return item;
    }

    private void applyTags(ItemMeta meta, String itemType, long expiresAt) {
        meta.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING, itemType);
        meta.getPersistentDataContainer().set(expiryKey, PersistentDataType.LONG, expiresAt);
    }

    private void appendLifetimeLore(ItemMeta meta, long expiresAt) {
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.add("");
        lore.add(color(expiresAt == 0L
                ? "&8Samozniszczenie: &aNigdy"
                : "&8Samozniszczenie za: &f" + formatDuration(expiresAt - System.currentTimeMillis())));
        meta.setLore(lore);
    }

    private void addEnchant(ItemMeta meta, String key, int level) {
        if (level <= 0) return;
        Enchantment enchantment = org.bukkit.Registry.ENCHANTMENT.get(NamespacedKey.minecraft(key));
        if (enchantment != null) {
            meta.addEnchant(enchantment, level, true);
        }
    }

    public String getType(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
    }

    public long getExpiry(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0L;
        Long value = item.getItemMeta().getPersistentDataContainer().get(expiryKey, PersistentDataType.LONG);
        return value == null ? 0L : value;
    }

    public boolean isExpired(ItemStack item) {
        long expiry = getExpiry(item);
        return expiry > 0L && System.currentTimeMillis() >= expiry;
    }

    private List<String> lore(String... lines) {
        return java.util.Arrays.stream(lines).map(this::color).toList();
    }

    private String color(String input) {
        String legacy = input.replaceAll("&#([A-Fa-f0-9]{6})", "§x§$1");
        // Convert hex strings to the section-code sequence expected by Bukkit.
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("&#([A-Fa-f0-9]{6})").matcher(input);
        StringBuffer out = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            String replacement = "§x" + "§" + hex.charAt(0) + "§" + hex.charAt(1)
                    + "§" + hex.charAt(2) + "§" + hex.charAt(3)
                    + "§" + hex.charAt(4) + "§" + hex.charAt(5);
            matcher.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return ChatColor.translateAlternateColorCodes('&', out.toString());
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
}
