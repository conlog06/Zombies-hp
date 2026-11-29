package de.conlog06.zombies.game;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.List;

/**
 * Persoenliches Sidebar-Scoreboard mit bis zu 15 Zeilen.
 */
public class Sidebar {

    private static final String[] ENTRIES = {
            "\u00A70", "\u00A71", "\u00A72", "\u00A73", "\u00A74", "\u00A75", "\u00A76", "\u00A77",
            "\u00A78", "\u00A79", "\u00A7a", "\u00A7b", "\u00A7c", "\u00A7d", "\u00A7e", "\u00A7f"
    };

    private final Scoreboard scoreboard;
    private final Objective objective;
    private int lineCount;

    public Sidebar(Player player, Component title) {
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.objective = scoreboard.registerNewObjective("zombies", Criteria.DUMMY, title);
        this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        player.setScoreboard(scoreboard);
    }

    public void setTitle(Component title) {
        objective.displayName(title);
    }

    public void setLines(List<Component> lines) {
        int size = Math.min(lines.size(), ENTRIES.length);
        for (int i = 0; i < size; i++) {
            String entry = ENTRIES[i];
            Team team = scoreboard.getTeam("zline" + i);
            if (team == null) {
                team = scoreboard.registerNewTeam("zline" + i);
                team.addEntry(entry);
            }
            team.prefix(lines.get(i));
            objective.getScore(entry).setScore(size - i);
        }
        for (int i = size; i < lineCount; i++) {
            Team team = scoreboard.getTeam("zline" + i);
            if (team != null) {
                team.unregister();
            }
            objective.getScore(ENTRIES[i]).resetScore();
        }
        lineCount = size;
    }
}
