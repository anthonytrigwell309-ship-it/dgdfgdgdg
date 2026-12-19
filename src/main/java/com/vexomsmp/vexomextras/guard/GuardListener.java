package com.vexomsmp.vexomextras.guard;

import com.vexomsmp.vexomextras.VexomExtrasPlugin;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.BoundingBox;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Basic, conservative checks. Thresholds are deliberately far above vanilla limits so lag
 * doesn't cause false flags. This is a supplement to a real anti-cheat (e.g. GrimAC), not a replacement.
 */
public class GuardListener implements Listener {

    private static final String ROOT = "guard.checks.";

    private final VexomExtrasPlugin plugin;
    private final GuardManager guard;
    private final Map<UUID, Deque<Long>> swings = new HashMap<>();
    private final Map<UUID, Long> lastClickFlag = new HashMap<>();

    public GuardListener(VexomExtrasPlugin plugin, GuardManager guard) {
        this.plugin = plugin;
        this.guard = guard;
    }

    // ---- reach (attacking) ----
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player) || !guard.checkEnabled("reach")) {
            return;
        }
        Player player = (Player) event.getDamager();
        if (guard.isExempt(player)) {
            return;
        }
        Entity target = event.getEntity();
        if (target.getWorld() != player.getWorld()) {
            return;
        }

        double distance = distanceToBox(player.getEyeLocation(), target.getBoundingBox());
        double max = plugin.getConfig().getDouble(ROOT + "reach.max-distance", 6.0);
        if (distance > max) {
            guard.flag(player, "reach", String.format("%.2f blocks", distance));
            if (plugin.getConfig().getBoolean(ROOT + "reach.cancel-hit", true)) {
                event.setCancelled(true);
            }
        }
    }

    // ---- reach (breaking blocks) ----
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!guard.checkEnabled("block-reach")) {
            return;
        }
        Player player = event.getPlayer();
        if (guard.isExempt(player)) {
            return;
        }
        Location center = event.getBlock().getLocation().add(0.5, 0.5, 0.5);
        if (center.getWorld() != player.getWorld()) {
            return;
        }
        double distance = player.getEyeLocation().distance(center);
        double max = plugin.getConfig().getDouble(ROOT + "block-reach.max-distance", 7.0);
        if (distance > max) {
            guard.flag(player, "block-reach", String.format("%.2f blocks", distance));
            if (plugin.getConfig().getBoolean(ROOT + "block-reach.cancel", true)) {
                event.setCancelled(true);
            }
        }
    }

    // ---- autoclicker (arm swings per second) ----
    @EventHandler(ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING || !guard.checkEnabled("autoclicker")) {
            return;
        }
        Player player = event.getPlayer();
        if (guard.isExempt(player)) {
            return;
        }

        long now = System.currentTimeMillis();
        Deque<Long> times = swings.computeIfAbsent(player.getUniqueId(), k -> new ArrayDeque<>());
        times.addLast(now);
        while (!times.isEmpty() && now - times.peekFirst() > 1000) {
            times.pollFirst();
        }

        int maxCps = plugin.getConfig().getInt(ROOT + "autoclicker.max-cps", 30);
        long last = lastClickFlag.getOrDefault(player.getUniqueId(), 0L);
        if (times.size() > maxCps && now - last > 1000) {
            lastClickFlag.put(player.getUniqueId(), now);
            guard.flag(player, "autoclicker", times.size() + " CPS");
        }
    }

    // ---- impossible head rotation ----
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null || !guard.checkEnabled("bad-pitch")) {
            return;
        }
        float pitch = event.getTo().getPitch();
        if (Math.abs(pitch) > 90.01f) {
            Player player = event.getPlayer();
            if (!guard.isExempt(player)) {
                guard.flag(player, "bad-pitch", "pitch " + pitch);
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        swings.remove(event.getPlayer().getUniqueId());
        lastClickFlag.remove(event.getPlayer().getUniqueId());
    }

    /** Distance from a point to the nearest point of a bounding box. */
    private double distanceToBox(Location from, BoundingBox box) {
        double x = Math.max(box.getMinX(), Math.min(from.getX(), box.getMaxX()));
        double y = Math.max(box.getMinY(), Math.min(from.getY(), box.getMaxY()));
        double z = Math.max(box.getMinZ(), Math.min(from.getZ(), box.getMaxZ()));
        double dx = from.getX() - x;
        double dy = from.getY() - y;
        double dz = from.getZ() - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
