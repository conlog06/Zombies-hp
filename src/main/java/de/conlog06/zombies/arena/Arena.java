package de.conlog06.zombies.arena;

import org.bukkit.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Eine Zombies-Arena: Lobby, Spieler-Spawns und Zombie-Spawns.
 */
public class Arena {

    private final String name;
    private String displayName;
    private Location lobby;
    private final List<Location> playerSpawns = new ArrayList<>();
    private final List<Location> zombieSpawns = new ArrayList<>();
    private int minPlayers = 1;
    private int maxPlayers = 8;

    public Arena(String name) {
        this.name = name;
        this.displayName = "<red>" + name;
    }

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Location getLobby() {
        return lobby;
    }

    public void setLobby(Location lobby) {
        this.lobby = lobby;
    }

    public List<Location> getPlayerSpawns() {
        return playerSpawns;
    }

    public List<Location> getZombieSpawns() {
        return zombieSpawns;
    }

    public int getMinPlayers() {
        return minPlayers;
    }

    public void setMinPlayers(int minPlayers) {
        this.minPlayers = Math.max(1, minPlayers);
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public void setMaxPlayers(int maxPlayers) {
        this.maxPlayers = Math.max(1, maxPlayers);
    }

    /**
     * Alle noetigen Punkte gesetzt?
     */
    public boolean isReady() {
        return lobby != null && lobby.getWorld() != null
                && !playerSpawns.isEmpty()
                && !zombieSpawns.isEmpty();
    }

    public Location playerSpawn(int index) {
        if (playerSpawns.isEmpty()) {
            return lobby;
        }
        return playerSpawns.get(Math.floorMod(index, playerSpawns.size())).clone();
    }

    public Location randomZombieSpawn(Random random) {
        Location spawn = zombieSpawns.get(random.nextInt(zombieSpawns.size())).clone();
        spawn.add(random.nextDouble() * 3.0 - 1.5, 0, random.nextDouble() * 3.0 - 1.5);
        return spawn;
    }

    public String describeMissing() {
        List<String> missing = new ArrayList<>();
        if (lobby == null) {
            missing.add("Lobby");
        }
        if (playerSpawns.isEmpty()) {
            missing.add("Spieler-Spawn");
        }
        if (zombieSpawns.isEmpty()) {
            missing.add("Zombie-Spawn");
        }
        return String.join(", ", missing);
    }
}
