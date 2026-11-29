package de.conlog06.zombies.game;

import de.conlog06.zombies.ZombiesPlugin;
import de.conlog06.zombies.arena.Arena;
import de.conlog06.zombies.util.Items;
import de.conlog06.zombies.util.Keys;
import de.conlog06.zombies.util.Messages;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Verwaltet alle Arenen-Partien und weiss, in welchem Spiel ein Spieler steckt.
 */
public class GameManager {

    private final ZombiesPlugin plugin;
    private final Map<String, GameInstance> games = new HashMap<>();
    private final Map<UUID, GameInstance> byPlayer = new HashMap<>();
    private final Map<UUID, GameInstance> byId = new HashMap<>();
    private boolean resetting;

    public GameManager(ZombiesPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    /**
     * Baut alle Partien neu auf. Nur moeglich, wenn niemand in einem Spiel ist.
     *
     * @return true, wenn neu geladen wurde
     */
    public boolean reload() {
        if (!canReload()) {
            return false;
        }
        resetting = true;
        try {
            for (GameInstance game : new ArrayList<>(games.values())) {
                game.forceClose();
            }
            games.clear();
            byPlayer.clear();
            byId.clear();
            for (Arena arena : plugin.getArenaManager().getArenas()) {
                create(arena);
            }
        } finally {
            resetting = false;
        }
        return true;
    }

    public boolean canReload() {
        for (GameInstance game : games.values()) {
            if (game.hasPlayers()) {
                return false;
            }
        }
        return true;
    }

    private GameInstance create(Arena arena) {
        String key = arena.getName().toLowerCase(Locale.ROOT);
        GameInstance existing = games.get(key);
        if (existing != null) {
            return existing;
        }
        GameInstance game = new GameInstance(plugin, arena);
        games.put(key, game);
        byId.put(game.getId(), game);
        return game;
    }

    /**
     * Legt fuer eine neu erstellte Arena eine Partie an.
     */
    public GameInstance register(Arena arena) {
        return arena == null ? null : create(arena);
    }

    /**
     * Entfernt die Partie einer geloeschten Arena.
     */
    public void removeArena(String name) {
        if (name == null) {
            return;
        }
        String key = name.toLowerCase(Locale.ROOT);
        GameInstance game = games.remove(key);
        if (game == null) {
            return;
        }
        resetting = true;
        try {
            game.forceClose();
        } finally {
            resetting = false;
        }
        byId.remove(game.getId());
        byPlayer.values().removeIf(value -> value == game);
    }

    public GameInstance get(Player player) {
        return byPlayer.get(player.getUniqueId());
    }

    public GameInstance byArena(String name) {
        if (name == null) {
            return firstAvailable();
        }
        return games.get(name.toLowerCase(Locale.ROOT));
    }

    public GameInstance firstAvailable() {
        for (GameInstance game : games.values()) {
            if (game.getState() == GameState.WAITING
                    && game.getPlayers().size() < game.getArena().getMaxPlayers()) {
                return game;
            }
        }
        for (GameInstance game : games.values()) {
            if (game.getState() == GameState.WAITING) {
                return game;
            }
        }
        return null;
    }

    public GameInstance byZombie(Entity entity) {
        String raw = Items.read(entity, Keys.GAME);
        if (raw == null) {
            return null;
        }
        try {
            return byId.get(UUID.fromString(raw));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public void join(Player player, String arenaName) {
        if (get(player) != null) {
            Messages.send(player, "Du bist bereits in einem Spiel.");
            return;
        }
        if (games.isEmpty()) {
            Messages.send(player, "Es sind noch keine Arenen eingerichtet. Ein Admin kann eine Arena erstellen.");
            return;
        }
        GameInstance game = byArena(arenaName);
        if (game == null) {
            Messages.send(player, "Diese Arena wurde nicht gefunden.");
            return;
        }
        game.join(player);
    }

    public void leave(Player player) {
        GameInstance game = get(player);
        if (game == null) {
            return;
        }
        game.leave(player, true);
    }

    public void bind(Player player, GameInstance game) {
        byPlayer.put(player.getUniqueId(), game);
    }

    public void unbind(Player player) {
        byPlayer.remove(player.getUniqueId());
    }

    public void unregister(GameInstance game) {
        String key = game.getArena().getName().toLowerCase(Locale.ROOT);
        games.remove(key, game);
        byId.remove(game.getId());
        byPlayer.values().removeIf(value -> value == game);
        if (!resetting) {
            Arena arena = plugin.getArenaManager().get(key);
            if (arena != null) {
                create(arena);
            }
        }
    }

    public void shutdown() {
        resetting = true;
        try {
            for (GameInstance game : new ArrayList<>(games.values())) {
                game.forceClose();
            }
            games.clear();
            byPlayer.clear();
            byId.clear();
        } finally {
            resetting = false;
        }
    }
}
