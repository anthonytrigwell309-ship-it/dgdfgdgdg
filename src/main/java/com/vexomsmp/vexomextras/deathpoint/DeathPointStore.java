package com.vexomsmp.vexomextras.deathpoint;

import com.vexomsmp.vexomextras.VexomExtrasPlugin;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

/** Stores the /deathpoint location in plugins/VexomExtras/deathpoint.yml. */
public class DeathPointStore {

    private final VexomExtrasPlugin plugin;
    private final File file;
    private FileConfiguration data;

    public DeathPointStore(VexomExtrasPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "deathpoint.yml");
    }

    public void load() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        data = YamlConfiguration.loadConfiguration(file);
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save deathpoint.yml", e);
        }
    }

    /** Name of the world the death point was set in, or null if none. */
    public String getWorldName() {
        return data.getString("point.world");
    }

    /** The saved death point, or null if none (or its world isn't loaded). */
    public Location get() {
        String worldName = data.getString("point.world");
        if (worldName == null) {
            return null;
        }
        World world = plugin.getServer().getWorld(worldName);
        if (world == null) {
            return null;
        }
        return new Location(world,
                data.getDouble("point.x"),
                data.getDouble("point.y"),
                data.getDouble("point.z"),
                (float) data.getDouble("point.yaw"),
                (float) data.getDouble("point.pitch"));
    }

    public void set(Location l) {
        data.set("point.world", l.getWorld().getName());
        data.set("point.x", l.getX());
        data.set("point.y", l.getY());
        data.set("point.z", l.getZ());
        data.set("point.yaw", (double) l.getYaw());
        data.set("point.pitch", (double) l.getPitch());
        save();
    }

    public void clear() {
        data.set("point", null);
        save();
    }
}
