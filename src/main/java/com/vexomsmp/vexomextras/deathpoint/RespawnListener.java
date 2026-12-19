package com.vexomsmp.vexomextras.deathpoint;

import com.vexomsmp.vexomextras.VexomExtrasPlugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Players who die in the death point's world respawn at the death point. */
public class RespawnListener implements Listener {

    private final VexomExtrasPlugin plugin;
    private final Set<UUID> diedInZone = new HashSet<>();

    public RespawnListener(VexomExtrasPlugin plugin) {
        this.plugin = plugin;
    }

    /** World where deaths trigger the teleport: the /deathpoint world if set, else config.yml. */
    private String zoneWorldName() {
        String saved = plugin.getDeathPointStore().getWorldName();
        return saved != null ? saved : plugin.getConfig().getString("death-point.world", "spawnworld");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        if (!plugin.getConfig().getBoolean("death-point.enabled", true)) {
            return;
        }
        Player player = event.getEntity();
        String zone = zoneWorldName();
        boolean match = player.getWorld().getName().equalsIgnoreCase(zone);
        debug(player.getName() + " died in world '" + player.getWorld().getName()
                + "' (death point world: '" + zone + "') -> " + (match ? "will teleport" : "ignored"));
        if (match) {
            diedInZone.add(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        if (!diedInZone.remove(event.getPlayer().getUniqueId())) {
            return;
        }
        if (!plugin.getConfig().getBoolean("death-point.enabled", true)) {
            return;
        }

        Location target = resolve();
        if (target == null) {
            return;
        }
        event.setRespawnLocation(target);
        debug("Respawn location for " + event.getPlayer().getName() + " set to " + describe(target));

        // Safety net: if another plugin moved them anyway, put them back a moment later.
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline() || player.isDead()) {
                return;
            }
            Location now = player.getLocation();
            boolean sameSpot = now.getWorld() == target.getWorld() && now.distanceSquared(target) < 4.0;
            if (!sameSpot) {
                debug(player.getName() + " was at " + describe(now) + " after respawn - teleporting back.");
                player.teleport(target);
            }
            effect(player);
        }, 5L);
    }

    /** Portal-style spiral, teleport sound and a title when someone is sent back to the death point. */
    private void effect(Player player) {
        if (!plugin.getConfig().getBoolean("death-point.effects", true)) {
            return;
        }
        player.playSound(player.getLocation(), "minecraft:entity.enderman.teleport", 1.0f, 1.0f);
        if (plugin.getConfig().getBoolean("death-point.title", true)) {
            player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "YOU DIED",
                    ChatColor.GRAY + "Back at spawn", 5, 40, 15);
        }

        final Particle portal = find("PORTAL");
        final Particle rod = find("END_ROD");
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!player.isOnline() || t >= 30) {
                    cancel();
                    return;
                }
                Location base = player.getLocation();
                double y = t * 0.075;
                double angle = t * 0.6;
                for (int i = 0; i < 3; i++) {
                    double a = angle + i * (2 * Math.PI / 3);
                    Location l = base.clone().add(Math.cos(a) * 0.9, y, Math.sin(a) * 0.9);
                    spawn(portal, l, 3);
                    spawn(rod, l, 1);
                }
                t++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private static Particle find(String name) {
        try {
            return Particle.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | LinkageError e) {
            return null;
        }
    }

    private static void spawn(Particle p, Location l, int count) {
        if (p == null || l.getWorld() == null) {
            return;
        }
        try {
            l.getWorld().spawnParticle(p, l, count, 0, 0, 0, 0);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private Location resolve() {
        Location saved = plugin.getDeathPointStore().get();
        if (saved != null) {
            return saved;
        }
        String zone = plugin.getConfig().getString("death-point.world", "spawnworld");
        World world = plugin.getServer().getWorld(zone);
        if (world == null) {
            plugin.getLogger().warning("World '" + zone + "' not found - run /deathpoint in-game to set a point.");
            return null;
        }
        return world.getSpawnLocation();
    }

    private void debug(String message) {
        if (plugin.getConfig().getBoolean("death-point.debug", false)) {
            plugin.getLogger().info(message);
        }
    }

    private String describe(Location l) {
        return l.getWorld().getName() + " " + String.format("%.1f %.1f %.1f", l.getX(), l.getY(), l.getZ());
    }
}
