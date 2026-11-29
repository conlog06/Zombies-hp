package de.conlog06.zombies.game;

import de.conlog06.zombies.player.Perk;
import de.conlog06.zombies.player.PlayerClass;
import de.conlog06.zombies.player.Weapon;
import de.conlog06.zombies.util.Messages;
import de.conlog06.zombies.util.PlayerSnapshot;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * Spielerbezogener Zustand innerhalb einer Partie.
 */
public class GamePlayer {

    private final UUID uuid;
    private final GameInstance game;
    private final PlayerSnapshot snapshot;
    private PlayerClass playerClass = PlayerClass.SOLDIER;
    private Weapon weapon = Weapon.PISTOL;
    private final Set<Perk> perks = EnumSet.noneOf(Perk.class);
    private int gold;
    private int kills;
    private boolean downed;
    private boolean eliminated;
    private long downedSince;
    private int selfRevives;
    private Sidebar sidebar;

    public GamePlayer(Player player, GameInstance game, PlayerSnapshot snapshot, int startGold) {
        this.uuid = player.getUniqueId();
        this.game = game;
        this.snapshot = snapshot;
        this.gold = startGold;
    }

    public UUID getUuid() {
        return uuid;
    }

    public GameInstance getGame() {
        return game;
    }

    public Player getPlayer() {
        return Bukkit.getPlayer(uuid);
    }

    public String getName() {
        Player player = getPlayer();
        return player != null ? player.getName() : "?";
    }

    public PlayerSnapshot getSnapshot() {
        return snapshot;
    }

    public PlayerClass getPlayerClass() {
        return playerClass;
    }

    public void setPlayerClass(PlayerClass playerClass) {
        this.playerClass = playerClass;
    }

    public Weapon getWeapon() {
        return weapon;
    }

    public void setWeapon(Weapon weapon) {
        this.weapon = weapon;
    }

    public Set<Perk> getPerks() {
        return perks;
    }

    public boolean hasPerk(Perk perk) {
        return perks.contains(perk);
    }

    public int getGold() {
        return gold;
    }

    public void addGold(int amount) {
        this.gold = Math.max(0, this.gold + amount);
    }

    public boolean spend(int amount) {
        if (gold < amount) {
            return false;
        }
        gold -= amount;
        return true;
    }

    public int getKills() {
        return kills;
    }

    public void addKill() {
        kills++;
    }

    public boolean isDowned() {
        return downed;
    }

    public void setDowned(boolean downed) {
        this.downed = downed;
    }

    public boolean isEliminated() {
        return eliminated;
    }

    public void setEliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }

    public boolean isAlive() {
        return !downed && !eliminated;
    }

    public long getDownedSince() {
        return downedSince;
    }

    public void setDownedSince(long downedSince) {
        this.downedSince = downedSince;
    }

    public int getSelfRevives() {
        return selfRevives;
    }

    public void setSelfRevives(int selfRevives) {
        this.selfRevives = selfRevives;
    }

    public Sidebar getSidebar() {
        return sidebar;
    }

    public void setSidebar(Sidebar sidebar) {
        this.sidebar = sidebar;
    }

    public void message(String text) {
        Player player = getPlayer();
        if (player != null) {
            Messages.send(player, text);
        }
    }

    public void actionBar(String text) {
        Player player = getPlayer();
        if (player != null) {
            Messages.actionBar(player, text);
        }
    }

    public double maxHealth() {
        Player player = getPlayer();
        if (player == null) {
            return 20.0;
        }
        return player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH) == null
                ? 20.0
                : player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
    }
}
