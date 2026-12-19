package com.vexomsmp.vexomextras.guard;

import com.vexomsmp.vexomextras.VexomExtrasPlugin;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * /vex sus            - online players the guard has flagged, most suspicious first (click a name to TP)
 * /vex sus <player>   - that player's violations in detail
 * /vex tp <player>    - teleport to a player and switch to spectator (what the click runs)
 * /vex back           - return to where you were and your old gamemode
 */
public class VexCommand implements TabExecutor {

    private static final String ROOT = "guard.sus.";

    private final VexomExtrasPlugin plugin;
    private final Map<UUID, Location> previousLocation = new HashMap<>();
    private final Map<UUID, GameMode> previousMode = new HashMap<>();

    public VexCommand(VexomExtrasPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Usage: /vex <sus|tp|back> [player]");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "sus":
                return sus(sender, args);
            case "tp":
                return tp(sender, args);
            case "back":
                return back(sender);
            default:
                sender.sendMessage(ChatColor.RED + "Usage: /vex <sus|tp|back> [player]");
                return true;
        }
    }

    // ------------------------------------------------------------------ /vex sus

    private boolean sus(CommandSender sender, String[] args) {
        GuardManager guard = plugin.getGuard();

        if (args.length >= 2) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player is not online.");
                return true;
            }
            Map<String, Double> map = guard.getViolations(target.getUniqueId());
            if (map.isEmpty()) {
                sender.sendMessage(ChatColor.GREEN + target.getName() + " looks clean.");
            } else {
                sender.sendMessage(ChatColor.YELLOW + target.getName() + " is sus:");
                map.forEach((check, vl) ->
                        sender.sendMessage(ChatColor.GRAY + " - " + check + ": " + (int) Math.ceil(vl)));
            }
            return true;
        }

        List<SimpleEntry<Player, Double>> rows = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            double total = guard.getViolations(p.getUniqueId()).values().stream()
                    .mapToDouble(Double::doubleValue).sum();
            if (total > 0) {
                rows.add(new SimpleEntry<>(p, total));
            }
        }
        rows.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        if (rows.isEmpty()) {
            sender.sendMessage(ChatColor.GREEN + "Nobody is acting sus right now.");
            return true;
        }

        sender.sendMessage(ChatColor.RED + "" + ChatColor.BOLD + "Sus players" + ChatColor.GRAY + " (click a name to teleport):");
        for (SimpleEntry<Player, Double> row : rows) {
            Player p = row.getKey();
            String checks = guard.getViolations(p.getUniqueId()).entrySet().stream()
                    .map(e -> e.getKey() + " " + (int) Math.ceil(e.getValue()))
                    .collect(Collectors.joining(", "));
            String detail = " - VL " + (int) Math.ceil(row.getValue()) + " (" + checks + ")";

            if (sender instanceof Player) {
                TextComponent name = new TextComponent(p.getName());
                name.setColor(net.md_5.bungee.api.ChatColor.WHITE);
                name.setBold(true);
                name.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/vex tp " + p.getName()));
                name.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        new Text("Click to teleport to " + p.getName() + " and spectate")));

                TextComponent rest = new TextComponent(detail);
                rest.setColor(net.md_5.bungee.api.ChatColor.GRAY);

                TextComponent line = new TextComponent("");
                line.addExtra(name);
                line.addExtra(rest);
                ((Player) sender).spigot().sendMessage(line);
            } else {
                sender.sendMessage(ChatColor.WHITE + p.getName() + ChatColor.GRAY + detail);
            }
        }
        return true;
    }

    // -------------------------------------------------------------------- /vex tp

    private boolean tp(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Players only.");
            return true;
        }
        Player staff = (Player) sender;

        if (args.length < 2) {
            staff.sendMessage(ChatColor.RED + "Usage: /vex tp <player>");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            staff.sendMessage(ChatColor.RED + "That player is not online.");
            return true;
        }
        if (target.equals(staff)) {
            staff.sendMessage(ChatColor.RED + "That's you.");
            return true;
        }

        // Remember where they were (only the first time, so /vex back always returns to the real start).
        previousLocation.putIfAbsent(staff.getUniqueId(), staff.getLocation());
        previousMode.putIfAbsent(staff.getUniqueId(), staff.getGameMode());

        staff.teleport(target.getLocation());

        String modeName = plugin.getConfig().getString(ROOT + "gamemode", "SPECTATOR");
        if (!modeName.equalsIgnoreCase("NONE")) {
            try {
                staff.setGameMode(GameMode.valueOf(modeName.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("guard.sus.gamemode '" + modeName + "' is not a gamemode.");
            }
        }

        for (String raw : plugin.getConfig().getStringList(ROOT + "run-commands")) {
            String cmd = raw.replace("%player%", staff.getName()).replace("%target%", target.getName());
            if (cmd.startsWith("/")) {
                cmd = cmd.substring(1);
            }
            staff.performCommand(cmd);
        }

        staff.sendMessage(ChatColor.GREEN + "Teleported to " + target.getName() + ". Use " + ChatColor.WHITE
                + "/vex back" + ChatColor.GREEN + " to return.");
        return true;
    }

    // ------------------------------------------------------------------ /vex back

    private boolean back(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Players only.");
            return true;
        }
        Player staff = (Player) sender;

        Location loc = previousLocation.remove(staff.getUniqueId());
        GameMode mode = previousMode.remove(staff.getUniqueId());
        if (loc == null) {
            staff.sendMessage(ChatColor.RED + "Nothing to go back to.");
            return true;
        }

        staff.teleport(loc);
        if (mode != null) {
            staff.setGameMode(mode);
        }
        staff.sendMessage(ChatColor.GREEN + "Back where you were.");
        return true;
    }

    // ----------------------------------------------------------------------- tab

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.addAll(List.of("sus", "tp", "back"));
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("sus") || args[0].equalsIgnoreCase("tp"))) {
            Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return out.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix)).collect(Collectors.toList());
    }
}
