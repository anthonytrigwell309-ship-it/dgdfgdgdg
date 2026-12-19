package com.vexomsmp.vexomextras.guard;

import com.vexomsmp.vexomextras.VexomExtrasPlugin;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Violation tracking, staff alerts and optional punishments. Alert-only unless you configure punish commands. */
public class GuardManager {

    private static final String ROOT = "guard.";

    private final VexomExtrasPlugin plugin;
    private final Map<UUID, Map<String, Double>> violations = new HashMap<>();
    private final Set<UUID> alertsOff = new HashSet<>();

    public GuardManager(VexomExtrasPlugin plugin) {
        this.plugin = plugin;
        // Violations fade: -1 per check every minute.
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::decay, 20L * 60, 20L * 60);
    }

    public boolean checkEnabled(String check) {
        return plugin.getConfig().getBoolean(ROOT + "checks." + check + ".enabled", true);
    }

    public boolean isExempt(Player player) {
        if (player.hasPermission("vexomextras.guard.bypass")) {
            return true;
        }
        if (plugin.getConfig().getBoolean(ROOT + "ignore-creative", true)) {
            GameMode mode = player.getGameMode();
            return mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR;
        }
        return false;
    }

    public void flag(Player player, String check, String info) {
        Map<String, Double> map = violations.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>());
        double vl = map.merge(check, 1.0, Double::sum);

        String message = ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString(ROOT + "alert-format",
                        "&8[&cGuard&8] &f%player% &7failed &c%check% &7(VL %vl%) &8%info%"))
                .replace("%player%", player.getName())
                .replace("%check%", check)
                .replace("%vl%", String.valueOf((int) vl))
                .replace("%info%", info);

        plugin.getLogger().info(ChatColor.stripColor(message));
        for (Player staff : plugin.getServer().getOnlinePlayers()) {
            if (staff.hasPermission("vexomextras.alerts") && !alertsOff.contains(staff.getUniqueId())) {
                staff.sendMessage(message);
            }
        }

        int punishVl = plugin.getConfig().getInt(ROOT + "checks." + check + ".punish-vl", 0);
        if (punishVl > 0 && vl >= punishVl) {
            map.put(check, 0.0);
            for (String raw : plugin.getConfig().getStringList(ROOT + "checks." + check + ".punish-commands")) {
                String cmd = raw.replace("%player%", player.getName());
                if (cmd.startsWith("/")) {
                    cmd = cmd.substring(1);
                }
                plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), cmd);
            }
        }
    }

    /** Toggles alerts for one staff member. Returns true if alerts are now ON. */
    public boolean toggleAlerts(UUID uuid) {
        if (alertsOff.remove(uuid)) {
            return true;
        }
        alertsOff.add(uuid);
        return false;
    }

    public Map<String, Double> getViolations(UUID uuid) {
        return violations.getOrDefault(uuid, new HashMap<>());
    }

    public void reset(UUID uuid) {
        violations.remove(uuid);
    }

    private void decay() {
        Iterator<Map.Entry<UUID, Map<String, Double>>> it = violations.entrySet().iterator();
        while (it.hasNext()) {
            Map<String, Double> map = it.next().getValue();
            map.replaceAll((k, v) -> v - 1.0);
            map.values().removeIf(v -> v <= 0);
            if (map.isEmpty()) {
                it.remove();
            }
        }
    }
}
