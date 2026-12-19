package com.vexomsmp.vexomextras.guard;

import com.vexomsmp.vexomextras.VexomExtrasPlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

/** /guard alerts | vl <player> | reset <player> */
public class GuardCommand implements CommandExecutor {

    private final VexomExtrasPlugin plugin;

    public GuardCommand(VexomExtrasPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        GuardManager guard = plugin.getGuard();
        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Usage: /guard <alerts|vl|reset> [player]");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "alerts":
                if (!(sender instanceof Player)) {
                    sender.sendMessage(ChatColor.RED + "Players only.");
                    return true;
                }
                boolean on = guard.toggleAlerts(((Player) sender).getUniqueId());
                sender.sendMessage(ChatColor.GREEN + "Guard alerts " + (on ? "ON" : "OFF") + ".");
                return true;

            case "vl": {
                Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null;
                if (target == null) {
                    sender.sendMessage(ChatColor.RED + "Usage: /guard vl <online player>");
                    return true;
                }
                Map<String, Double> map = guard.getViolations(target.getUniqueId());
                if (map.isEmpty()) {
                    sender.sendMessage(ChatColor.GREEN + target.getName() + " has no violations.");
                } else {
                    sender.sendMessage(ChatColor.YELLOW + target.getName() + " violations:");
                    map.forEach((check, vl) -> sender.sendMessage(ChatColor.GRAY + " - " + check + ": " + (int) Math.ceil(vl)));
                }
                return true;
            }

            case "reset": {
                OfflinePlayer target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null;
                if (target == null) {
                    sender.sendMessage(ChatColor.RED + "Usage: /guard reset <online player>");
                    return true;
                }
                guard.reset(target.getUniqueId());
                sender.sendMessage(ChatColor.GREEN + "Cleared violations for " + target.getName() + ".");
                return true;
            }

            default:
                sender.sendMessage(ChatColor.RED + "Usage: /guard <alerts|vl|reset> [player]");
                return true;
        }
    }
}
