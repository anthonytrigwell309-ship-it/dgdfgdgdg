package com.vexomsmp.vexomextras;

import com.vexomsmp.vexomextras.deathpoint.DeathPointCommand;
import com.vexomsmp.vexomextras.deathpoint.DeathPointStore;
import com.vexomsmp.vexomextras.deathpoint.RespawnListener;
import com.vexomsmp.vexomextras.guard.GuardCommand;
import com.vexomsmp.vexomextras.guard.GuardListener;
import com.vexomsmp.vexomextras.guard.GuardManager;
import com.vexomsmp.vexomextras.guard.VexCommand;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public class VexomExtrasPlugin extends JavaPlugin {

    private DeathPointStore deathPointStore;
    private GuardManager guard;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // --- DeathPoint: die in the chosen world -> respawn at /deathpoint ---
        deathPointStore = new DeathPointStore(this);
        deathPointStore.load();
        getServer().getPluginManager().registerEvents(new RespawnListener(this), this);
        getCommand("deathpoint").setExecutor(new DeathPointCommand(this));
        getServer().getScheduler().runTask(this, () -> {
            String zone = getConfig().getString("death-point.world", "spawnworld");
            if (deathPointStore.getWorldName() == null && getServer().getWorld(zone) == null) {
                StringBuilder names = new StringBuilder();
                getServer().getWorlds().forEach(w -> names.append(w.getName()).append(" "));
                getLogger().warning("death-point: no world named '" + zone + "' is loaded. Loaded worlds: "
                        + names + "- run /deathpoint in-game, or set death-point.world in config.yml.");
            }
        });

        // --- Guard: basic alert-only anti-cheat checks ---
        guard = new GuardManager(this);
        getCommand("guard").setExecutor(new GuardCommand(this));
        getCommand("vex").setExecutor(new VexCommand(this));
        if (getConfig().getBoolean("guard.enabled", true)) {
            getServer().getPluginManager().registerEvents(new GuardListener(this, guard), this);
        }

        getLogger().info("VexomExtras enabled.");
    }

    public DeathPointStore getDeathPointStore() {
        return deathPointStore;
    }

    public GuardManager getGuard() {
        return guard;
    }

    // /vexomextras reload
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            sender.sendMessage("VexomExtras config reloaded.");
            return true;
        }
        sender.sendMessage("Usage: /" + label + " reload");
        return true;
    }
}
