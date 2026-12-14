package pl.berrysmp.berryamethyst;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

public final class AmethystListener implements Listener {
    private final BerryAmethystPlugin plugin;
    private final AmethystItems items;
    private final Set<UUID> processing = new HashSet<>();

    public AmethystListener(BerryAmethystPlugin plugin, AmethystItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (processing.contains(player.getUniqueId())) return;

        ItemStack tool = player.getInventory().getItemInMainHand();
        String type = items.getType(tool);
        if (type == null) return;

        if (items.isExpired(tool)) {
            player.getInventory().setItemInMainHand(null);
            player.sendMessage(plugin.message("expired"));
            return;
        }

        processing.add(player.getUniqueId());
        try {
            if (AmethystItems.PICKAXE.equals(type)
                    && tool.getType() == Material.NETHERITE_PICKAXE) {
                mineArea(player, event.getBlock(), tool);
            } else if (AmethystItems.CHOPPER.equals(type)
                    && tool.getType() == Material.NETHERITE_AXE
                    && isLog(event.getBlock().getType())) {
                chopTree(player, event.getBlock(), tool);
            }
        } finally {
            processing.remove(player.getUniqueId());
        }
    }

    private void mineArea(Player player, Block center, ItemStack tool) {
        Vector direction = player.getEyeLocation().getDirection();
        double x = Math.abs(direction.getX());
        double y = Math.abs(direction.getY());
        double z = Math.abs(direction.getZ());
        int radius = Math.max(1, Math.min(2, plugin.getConfig().getInt("settings.pickaxe.radius", 1)));

        spawnMiningParticles(center.getLocation().add(0.5, 0.5, 0.5));

        for (int first = -radius; first <= radius; first++) {
            for (int second = -radius; second <= radius; second++) {
                if (first == 0 && second == 0) continue;

                Block target;
                if (y >= x && y >= z) {
                    target = center.getRelative(first, 0, second);
                } else if (x >= z) {
                    target = center.getRelative(0, first, second);
                } else {
                    target = center.getRelative(first, second, 0);
                }

                if (!isMineable(target, tool)) continue;
                breakExtraBlock(player, target, tool, true);
            }
        }
    }

    private boolean isMineable(Block block, ItemStack tool) {
        if (block.isEmpty() || block.isLiquid()) return false;
        Material type = block.getType();
        if (type == Material.BEDROCK || type == Material.BARRIER
                || type == Material.END_PORTAL_FRAME || type == Material.END_PORTAL
                || type == Material.COMMAND_BLOCK || type == Material.CHAIN_COMMAND_BLOCK
                || type == Material.REPEATING_COMMAND_BLOCK || type == Material.STRUCTURE_BLOCK
                || type == Material.JIGSAW) {
            return false;
        }
        return block.isPreferredTool(tool);
    }

    private void chopTree(Player player, Block origin, ItemStack tool) {
        int maxLogs = Math.max(1, plugin.getConfig().getInt("settings.tree-chopper-max-logs", 250));
        Set<Block> visited = new HashSet<>();
        List<Block> treeLogs = new ArrayList<>();
        Queue<Block> queue = new ArrayDeque<>();
        queue.add(origin);
        visited.add(origin);

        while (!queue.isEmpty() && treeLogs.size() < maxLogs) {
            Block current = queue.poll();
            if (!isLog(current.getType())) continue;
            treeLogs.add(current);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Block neighbour = current.getRelative(dx, dy, dz);
                        if (visited.add(neighbour) && isLog(neighbour.getType())) {
                            queue.add(neighbour);
                        }
                    }
                }
            }
        }

        for (Block log : treeLogs) {
            if (log.equals(origin)) continue;
            breakExtraBlock(player, log, tool, false);
        }
    }

    private boolean isLog(Material material) {
        String name = material.name();
        return name.endsWith("_LOG") || name.endsWith("_WOOD")
                || name.endsWith("_STEM") || name.endsWith("_HYPHAE");
    }

    private void breakExtraBlock(Player player, Block block, ItemStack tool, boolean pickaxeParticles) {
        if (block.isEmpty()) return;
        org.bukkit.event.block.BlockBreakEvent extra = new BlockBreakEvent(block, player);
        Bukkit.getPluginManager().callEvent(extra);
        if (extra.isCancelled()) return;

        org.bukkit.Location particleLocation = block.getLocation().add(0.5, 0.5, 0.5);
        if (extra.isDropItems()) {
            block.breakNaturally(tool, true, extra.getExpToDrop() > 0);
        } else {
            block.setType(Material.AIR, false);
        }
        if (pickaxeParticles && block.isEmpty()) {
            spawnMiningParticles(particleLocation);
        }
    }

    public void spawnPickaxeAura(Player player) {
        if (!plugin.getConfig().getBoolean("settings.pickaxe.particles.enabled", true)
                || !plugin.getConfig().getBoolean("settings.pickaxe.particles.ambient", true)) {
            return;
        }

        ItemStack held = player.getInventory().getItemInMainHand();
        if (!AmethystItems.PICKAXE.equals(items.getType(held)) || items.isExpired(held)) {
            return;
        }

        org.bukkit.Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();
        Vector right = new Vector(-direction.getZ(), 0, direction.getX());
        if (right.lengthSquared() < 0.0001) {
            right = new Vector(1, 0, 0);
        } else {
            right.normalize();
        }
        Vector up = right.clone().crossProduct(direction).normalize();
        org.bukkit.Location base = eye.clone().add(direction.clone().multiply(1.25));
        int count = Math.max(1, Math.min(6,
                plugin.getConfig().getInt("settings.pickaxe.particles.ambient-count", 2)));
        java.util.concurrent.ThreadLocalRandom random = java.util.concurrent.ThreadLocalRandom.current();

        for (int i = 0; i < count; i++) {
            double side = random.nextDouble(-0.9, 0.9);
            double vertical = random.nextDouble(-0.65, 0.65);
            org.bukkit.Location point = base.clone()
                    .add(right.clone().multiply(side))
                    .add(up.clone().multiply(vertical));
            player.spawnParticle(org.bukkit.Particle.WITCH, point, 1, 0.015, 0.015, 0.015, 0.0);
            if (i % 2 == 0) {
                player.spawnParticle(org.bukkit.Particle.PORTAL, point, 1, 0.025, 0.025, 0.025, 0.01);
            }
        }
    }

    private void spawnMiningParticles(org.bukkit.Location location) {
        if (!plugin.getConfig().getBoolean("settings.pickaxe.particles.enabled", true)) {
            return;
        }
        int count = Math.max(1, Math.min(24,
                plugin.getConfig().getInt("settings.pickaxe.particles.mining-count", 8)));
        location.getWorld().spawnParticle(org.bukkit.Particle.WITCH, location,
                count, 0.28, 0.28, 0.28, 0.01);
        location.getWorld().spawnParticle(org.bukkit.Particle.PORTAL, location,
                Math.max(2, count / 2), 0.22, 0.22, 0.22, 0.08);
    }

    public void removeExpired(Player player) {
        removeExpiredFrom(player.getInventory());
        removeExpiredFrom(player.getEnderChest());

        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (items.isExpired(armor)) {
                player.getInventory().remove(armor);
            }
        }
        ItemStack offhand = player.getInventory().getItemInOffHand();
        if (items.isExpired(offhand)) {
            player.getInventory().setItemInOffHand(null);
        }
    }

    private void removeExpiredFrom(Inventory inventory) {
        ItemStack[] contents = inventory.getContents();
        boolean changed = false;
        for (int i = 0; i < contents.length; i++) {
            if (items.isExpired(contents[i])) {
                contents[i] = null;
                changed = true;
            }
        }
        if (changed) inventory.setContents(contents);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> removeExpired(event.getPlayer()));
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        removeExpiredFrom(event.getInventory());
    }
}
