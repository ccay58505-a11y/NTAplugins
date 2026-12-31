package vn.heopcmc.homegui;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public class HomeData {
    private final File file;
    private final FileConfiguration config;

    public HomeData(HomeGUI plugin) {
        this.file = new File(plugin.getDataFolder(), "homes.yml");
        if (!file.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void setHome(UUID uuid, String key, Location loc) {
        String path = "players." + uuid + "." + key;
        writeLoc(path, loc);
    }

    public Location getHome(UUID uuid, String key) {
        return readLoc("players." + uuid + "." + key);
    }

    public void deleteHome(UUID uuid, String key) {
        config.set("players." + uuid + "." + key, null);
        save();
    }

    public void setTeamHome(String teamName, Location loc) {
        writeLoc("teams." + teamName.toLowerCase(), loc);
    }

    public Location getTeamHome(String teamName) {
        return readLoc("teams." + teamName.toLowerCase());
    }

    public void deleteTeamHome(String teamName) {
        config.set("teams." + teamName.toLowerCase(), null);
        save();
    }

    private void writeLoc(String path, Location loc) {
        config.set(path + ".world", loc.getWorld().getName());
        config.set(path + ".x", loc.getX());
        config.set(path + ".y", loc.getY());
        config.set(path + ".z", loc.getZ());
        config.set(path + ".yaw", loc.getYaw());
        config.set(path + ".pitch", loc.getPitch());
        save();
    }

    private Location readLoc(String path) {
        if (!config.contains(path + ".world")) return null;
        World world = Bukkit.getWorld(config.getString(path + ".world"));
        if (world == null) return null;
        return new Location(
                world,
                config.getDouble(path + ".x"),
                config.getDouble(path + ".y"),
                config.getDouble(path + ".z"),
                (float) config.getDouble(path + ".yaw"),
                (float) config.getDouble(path + ".pitch")
        );
    }
}
