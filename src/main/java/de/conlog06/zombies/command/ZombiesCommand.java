package de.conlog06.zombies.command;

import de.conlog06.zombies.ZombiesPlugin;
import de.conlog06.zombies.arena.Arena;
import de.conlog06.zombies.arena.ArenaManager;
import de.conlog06.zombies.game.GameInstance;
import de.conlog06.zombies.game.GameManager;
import de.conlog06.zombies.util.LocationUtil;
import de.conlog06.zombies.util.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /zombies - Spielerbefehle und Arena-Setup.
 */
public class ZombiesCommand implements CommandExecutor, TabCompleter {

    private final ZombiesPlugin plugin;
    private final ArenaManager arenaManager;
    private final GameManager gameManager;

    public ZombiesCommand(ZombiesPlugin plugin) {
        this.plugin = plugin;
        this.arenaManager = plugin.getArenaManager();
        this.gameManager = plugin.getGameManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "join", "play" -> join(sender, args);
            case "leave", "quit" -> leave(sender);
            case "start" -> start(sender, args);
            case "arena", "arenen" -> arena(sender, args);
            case "reload" -> reload(sender);
            case "help" -> help(sender);
            default -> help(sender);
        }
        return true;
    }

    private void join(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (!player.hasPermission("zombies.play")) {
            Messages.send(player, "<red>Du darfst nicht mitspielen.");
            return;
        }
        gameManager.join(player, args.length > 1 ? args[1] : null);
    }

    private void leave(CommandSender sender) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (gameManager.get(player) == null) {
            Messages.send(player, "Du bist in keinem Spiel.");
            return;
        }
        gameManager.leave(player);
    }

    private void start(CommandSender sender, String[] args) {
        if (!sender.hasPermission("zombies.admin")) {
            noPermission(sender);
            return;
        }
        GameInstance game = args.length > 1 ? gameManager.byArena(args[1]) : gameManager.firstAvailable();
        if (game == null) {
            Messages.send(sender, "Keine passende Arena gefunden.");
            return;
        }
        if (game.getState() != de.conlog06.zombies.game.GameState.WAITING) {
            Messages.send(sender, "In dieser Arena laeuft bereits eine Partie.");
            return;
        }
        if (game.getPlayers().isEmpty()) {
            Messages.send(sender, "In dieser Arena ist niemand.");
            return;
        }
        game.forceStart();
        Messages.send(sender, "Partie gestartet.");
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission("zombies.admin")) {
            noPermission(sender);
            return;
        }
        if (!plugin.reloadPlugin()) {
            Messages.send(sender, "<red>Reload nicht moeglich: Es sind noch Spieler in einer Partie.");
            return;
        }
        Messages.send(sender, "Konfiguration und Arenen neu geladen.");
    }

    private void arena(CommandSender sender, String[] args) {
        if (!sender.hasPermission("zombies.admin")) {
            noPermission(sender);
            return;
        }
        if (args.length < 2) {
            Messages.send(sender, "Nutzung: <white>/zombies arena <create|delete|list|lobby|addplayerspawn|addzombiespawn|tp> <name>");
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            arenaManager.info(sender);
            return;
        }
        if (args.length < 3) {
            Messages.send(sender, "Bitte gib einen Arena-Namen an.");
            return;
        }
        String name = args[2];
        Arena arena = arenaManager.get(name);

        switch (action) {
            case "create" -> {
                if (arena != null) {
                    Messages.send(sender, "Eine Arena mit diesem Namen existiert bereits.");
                    return;
                }
                Arena created = arenaManager.create(name);
                gameManager.register(created);
                Messages.send(sender, "Arena <white>" + name + " <gray>erstellt. Setze jetzt Lobby und Spawns.");
                Messages.send(sender, "Tipp: <white>/zombies arena lobby " + name);
            }
            case "delete" -> {
                GameInstance running = gameManager.byArena(name);
                if (running != null && running.hasPlayers()) {
                    Messages.send(sender, "<red>In dieser Arena sind noch Spieler. Sie muss zuerst leer sein.");
                    return;
                }
                if (!arenaManager.delete(name)) {
                    Messages.send(sender, "Diese Arena existiert nicht.");
                    return;
                }
                gameManager.removeArena(name);
                Messages.send(sender, "Arena <white>" + name + " <gray>geloescht.");
            }
            case "lobby" -> {
                Player player = player(sender);
                if (player == null || arena == null) {
                    if (arena == null) {
                        Messages.send(sender, "Diese Arena existiert nicht.");
                    }
                    return;
                }
                arena.setLobby(LocationUtil.center(player.getLocation()));
                arenaManager.save();
                Messages.send(sender, "Lobby fuer <white>" + name + " <gray>gesetzt.");
            }
            case "addplayerspawn", "playerspawn" -> {
                Player player = player(sender);
                if (player == null || arena == null) {
                    if (arena == null) {
                        Messages.send(sender, "Diese Arena existiert nicht.");
                    }
                    return;
                }
                arena.getPlayerSpawns().add(LocationUtil.center(player.getLocation()));
                arenaManager.save();
                Messages.send(sender, "Spieler-Spawn hinzugefuegt <gray>(" + arena.getPlayerSpawns().size() + " insgesamt).");
            }
            case "addzombiespawn", "zombiespawn" -> {
                Player player = player(sender);
                if (player == null || arena == null) {
                    if (arena == null) {
                        Messages.send(sender, "Diese Arena existiert nicht.");
                    }
                    return;
                }
                arena.getZombieSpawns().add(LocationUtil.center(player.getLocation()));
                arenaManager.save();
                Messages.send(sender, "Zombie-Spawn hinzugefuegt <gray>(" + arena.getZombieSpawns().size() + " insgesamt).");
            }
            case "tp" -> {
                Player player = player(sender);
                if (player == null || arena == null) {
                    if (arena == null) {
                        Messages.send(sender, "Diese Arena existiert nicht.");
                    }
                    return;
                }
                if (arena.getLobby() == null) {
                    Messages.send(sender, "Fuer diese Arena ist noch keine Lobby gesetzt.");
                    return;
                }
                player.teleport(arena.getLobby());
                Messages.send(sender, "Teleportiert zur Lobby von <white>" + name + ".");
            }
            case "displayname" -> {
                if (arena == null) {
                    Messages.send(sender, "Diese Arena existiert nicht.");
                    return;
                }
                if (args.length < 4) {
                    Messages.send(sender, "Nutzung: <white>/zombies arena displayname <name> <Anzeigename>");
                    return;
                }
                StringBuilder builder = new StringBuilder();
                for (int i = 3; i < args.length; i++) {
                    if (i > 3) {
                        builder.append(' ');
                    }
                    builder.append(args[i]);
                }
                arena.setDisplayName(builder.toString());
                arenaManager.save();
                Messages.send(sender, "Anzeigename gesetzt: " + arena.getDisplayName());
            }
            case "info" -> {
                if (arena == null) {
                    Messages.send(sender, "Diese Arena existiert nicht.");
                    return;
                }
                Messages.send(sender, "Arena <white>" + arena.getName() + "<gray>: "
                        + (arena.isReady() ? "<green>bereit" : "<red>" + arena.describeMissing()));
                Messages.send(sender, "Lobby: <white>" + (arena.getLobby() == null ? "-" : LocationUtil.serialize(arena.getLobby())));
                Messages.send(sender, "Spieler-Spawns: <white>" + arena.getPlayerSpawns().size()
                        + " <gray>| Zombie-Spawns: <white>" + arena.getZombieSpawns().size());
            }
            default -> Messages.send(sender, "Unbekannte Aktion. Nutze <white>/zombies help<gray>.");
        }
    }

    private void help(CommandSender sender) {
        Messages.raw(sender, "<dark_gray>―――― <red><bold>ZOMBIES <dark_gray>――――");
        Messages.raw(sender, "<white>/zombies join [arena] <dark_gray>- <gray>Partie beitreten");
        Messages.raw(sender, "<white>/zombies leave <dark_gray>- <gray>Partie verlassen");
        if (sender.hasPermission("zombies.admin")) {
            Messages.raw(sender, "<white>/zombies start [arena] <dark_gray>- <gray>Partie sofort starten");
            Messages.raw(sender, "<white>/zombies arena create <name> <dark_gray>- <gray>Arena erstellen");
            Messages.raw(sender, "<white>/zombies arena lobby <name> <dark_gray>- <gray>Lobby an deiner Position setzen");
            Messages.raw(sender, "<white>/zombies arena addplayerspawn <name> <dark_gray>- <gray>Spieler-Spawn setzen");
            Messages.raw(sender, "<white>/zombies arena addzombiespawn <name> <dark_gray>- <gray>Zombie-Spawn setzen");
            Messages.raw(sender, "<white>/zombies arena list <dark_gray>- <gray>Arenen anzeigen");
            Messages.raw(sender, "<white>/zombies arena tp <name> <dark_gray>- <gray>Zur Arena-Lobby teleportieren");
            Messages.raw(sender, "<white>/zombies reload <dark_gray>- <gray>Config und Arenen neu laden");
        }
        Messages.raw(sender, "<gray>Im Spiel: <white>Kompass <gray>= Klasse, <white>Netherstern <gray>= Shop, <white>Bett <gray>= verlassen");
    }

    private Player player(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        Messages.send(sender, "Dieser Befehl ist nur fuer Spieler.");
        return null;
    }

    private void noPermission(CommandSender sender) {
        Messages.send(sender, "<red>Dazu hast du keine Berechtigung.");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (String option : List.of("join", "leave", "help", "arena", "start", "reload")) {
                if (option.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    completions.add(option);
                }
            }
            return completions;
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("join") || args[0].equalsIgnoreCase("start")) {
                completions.addAll(arenaManager.getNames());
            } else if (args[0].equalsIgnoreCase("arena")) {
                completions.addAll(List.of("create", "delete", "list", "lobby", "addplayerspawn",
                        "addzombiespawn", "tp", "info", "displayname"));
            }
            return completions;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("arena")) {
            completions.addAll(arenaManager.getNames());
        }
        return completions;
    }
}
