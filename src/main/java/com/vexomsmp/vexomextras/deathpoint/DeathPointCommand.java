package com.vexomsmp.vexomextras.deathpoint;

import com.vexomsmp.vexomextras.VexomExtrasPlugin;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * /deathpoint         - stand where players should respawn; dying in THIS world sends them here.
 * /deathpoint clear   - remove it (falls back to config.yml's world spawn point).
 */
public class DeathPointCommand implements CommandExecutor {

    private final VexomExtrasPlugin plugin;

    public DeathPointCommand(VexomExtrasPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("clear")) {
            plugin.getDeathPointStore().clear();
            sender.sendMessage(ChatColor.YELLOW + "Death point cleared. Using config.yml / the world's spawn point again.");
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Run this in-game, standing where players should respawn.");
            return true;
        }

        Player player = (Player) sender;
        Location l = player.getLocation();
        plugin.getDeathPointStore().set(l);
        player.sendMessage(ChatColor.GREEN + "Death point set! Anyone who dies in world '" + l.getWorld().getName()
                + "' will respawn here (" + l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ() + ").");
        return true;
    }
}
