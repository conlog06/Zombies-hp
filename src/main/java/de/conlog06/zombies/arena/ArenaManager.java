package de.conlog06.zombies.arena;

import de.conlog06.zombies.ZombiesPlugin;
import de.conlog06.zombies.util.LocationUtil;
import de.conlog06.zombies.util.Messages;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Laedt und speichert Arenen aus plugins/Zombies/arenas.yml.
 */
public class ArenaManager {

    private final ZombiesPlugin plugin;
    private final File file;
    private final Map<String, Arena> arenas = new LinkedHashMap<>();

    public ArenaManager(ZombiesPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "arenas.yml");
    }

    public void load() {
        arenas.clear();
        if (!file.exists()) {
            plugin.saveResource("arenas.yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = config.getConfigurationSection("arenas");
        if (root == null) {
            return;
        }
        for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            if (section == null) {
                continue;
            }
            Arena arena = new Arena(key);
            arena.setDisplayName(section.getString("display-name", "<red>" + key));
            arena.setLobby(LocationUtil.deserialize(section.getString("lobby")));
            arena.setMinPlayers(section.getInt("min-players", 1));
            arena.setMaxPlayers(section.getInt("max-players", 8));
            for (String spawn : section.getStringList("player-spawns")) {
                Location location = LocationUtil.deserialize(spawn);
                if (location != null) {
                    arena.getPlayerSpawns().add(location);
                }
            }
            for (String spawn : section.getStringList("zombie-spawns")) {
                Location location = LocationUtil.deserialize(spawn);
                if (location != null) {
                    arena.getZombieSpawns().add(location);
                }
            }
            arenas.put(key.toLowerCase(Locale.ROOT), arena);
        }
    }

    public void save() {
        YamlConfiguration config = new YamlConfiguration();
        ConfigurationSection root = config.createSection("arenas");
        for (Arena arena : arenas.values()) {
            ConfigurationSection section = root.createSection(arena.getName());
            section.set("display-name", arena.getDisplayName());
            section.set("min-players", arena.getMinPlayers());
            section.set("max-players", arena.getMaxPlayers());
            if (arena.getLobby() != null) {
                section.set("lobby", LocationUtil.serialize(arena.getLobby()));
            }
            List<String> playerSpawns = new ArrayList<>();
            for (Location location : arena.getPlayerSpawns()) {
                playerSpawns.add(LocationUtil.serialize(location));
            }
            section.set("player-spawns", playerSpawns);
            List<String> zombieSpawns = new ArrayList<>();
            for (Location location : arena.getZombieSpawns()) {
                zombieSpawns.add(LocationUtil.serialize(location));
            }
            section.set("zombie-spawns", zombieSpawns);
        }
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("arenas.yml konnte nicht gespeichert werden: " + exception.getMessage());
        }
    }

    public Arena create(String name) {
        Arena arena = new Arena(name);
        arena.setDisplayName("<red>" + name);
        arena.setMinPlayers(plugin.getConfig().getInt("settings.min-players", 1));
        arena.setMaxPlayers(plugin.getConfig().getInt("settings.max-players", 8));
        arenas.put(name.toLowerCase(Locale.ROOT), arena);
        save();
        return arena;
    }

    public boolean delete(String name) {
        Arena removed = arenas.remove(name.toLowerCase(Locale.ROOT));
        if (removed == null) {
            return false;
        }
        save();
        return true;
    }

    public Arena get(String name) {
        if (name == null) {
            return null;
        }
        return arenas.get(name.toLowerCase(Locale.ROOT));
    }

    public Arena first() {
        return arenas.values().stream().findFirst().orElse(null);
    }

    public Collection<Arena> getArenas() {
        return arenas.values();
    }

    public Collection<String> getNames() {
        return arenas.keySet();
    }

    public void info(org.bukkit.command.CommandSender sender) {
        if (arenas.isEmpty()) {
            Messages.send(sender, "Es sind noch keine Arenen vorhanden. Erstelle eine mit <white>/zombies arena create <name><gray>.");
            return;
        }
        Messages.send(sender, "Arenen:");
        for (Arena arena : arenas.values()) {
            String status = arena.isReady()
                    ? "<green>bereit"
                    : "<red>unvollstaendig <gray>(" + arena.describeMissing() + ")";
            Messages.raw(sender, " <gray>- <white>" + arena.getName() + " <dark_gray>» " + status
                    + " <dark_gray>[<white>" + arena.getPlayerSpawns().size() + "<gray> Spieler-Spawns, <white>"
                    + arena.getZombieSpawns().size() + "<gray> Zombie-Spawns]");
        }
    }
}
