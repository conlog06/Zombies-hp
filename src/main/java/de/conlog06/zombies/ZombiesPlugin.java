package de.conlog06.zombies;

import de.conlog06.zombies.arena.ArenaManager;
import de.conlog06.zombies.command.ZombiesCommand;
import de.conlog06.zombies.game.GameManager;
import de.conlog06.zombies.listener.GameListener;
import de.conlog06.zombies.util.Keys;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class ZombiesPlugin extends JavaPlugin {

    private static ZombiesPlugin instance;

    private ArenaManager arenaManager;
    private GameManager gameManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        Keys.init(this);

        arenaManager = new ArenaManager(this);
        arenaManager.load();

        gameManager = new GameManager(this);

        ZombiesCommand command = new ZombiesCommand(this);
        PluginCommand pluginCommand = getCommand("zombies");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        getServer().getPluginManager().registerEvents(new GameListener(this), this);
        getLogger().info("Zombies aktiviert - " + arenaManager.getArenas().size() + " Arena(s) geladen.");
    }

    @Override
    public void onDisable() {
        if (gameManager != null) {
            gameManager.shutdown();
        }
        if (arenaManager != null) {
            arenaManager.save();
        }
    }

    /**
     * Laedt Config und Arenen neu und baut die Spiele neu auf.
     *
     * @return false, wenn gerade Spieler in einem Spiel sind
     */
    public boolean reloadPlugin() {
        if (!gameManager.canReload()) {
            return false;
        }
        reloadConfig();
        arenaManager.load();
        gameManager.reload();
        return true;
    }

    public static ZombiesPlugin get() {
        return instance;
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }

    public GameManager getGameManager() {
        return gameManager;
    }
}
