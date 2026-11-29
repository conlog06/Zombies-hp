package de.conlog06.zombies.util;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

/**
 * Sichert Inventar, Position und Status eines Spielers, damit nach dem Spiel
 * alles wiederhergestellt werden kann.
 */
public class PlayerSnapshot {

    private final Location location;
    private final ItemStack[] inventory;
    private final ItemStack[] armor;
    private final GameMode gameMode;
    private final double health;
    private final int foodLevel;
    private final float walkSpeed;
    private final int level;
    private final float exp;

    public PlayerSnapshot(Player player) {
        this.location = player.getLocation().clone();
        this.inventory = player.getInventory().getContents();
        this.armor = player.getInventory().getArmorContents();
        this.gameMode = player.getGameMode();
        this.health = player.getHealth();
        this.foodLevel = player.getFoodLevel();
        this.walkSpeed = player.getWalkSpeed();
        this.level = player.getLevel();
        this.exp = player.getExp();
    }

    public Location getLocation() {
        return location.clone();
    }

    public void restore(Player player) {
        player.setInvulnerable(false);
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.getInventory().clear();
        player.getInventory().setContents(inventory);
        player.getInventory().setArmorContents(armor);
        player.setGameMode(gameMode);
        player.teleport(location);
        player.setWalkSpeed(walkSpeed);
        player.setLevel(level);
        player.setExp(exp);
        player.setFoodLevel(foodLevel);
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(20.0);
        }
        double target = Math.max(1.0, Math.min(health, player.getMaxHealth()));
        player.setHealth(target);
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        player.updateInventory();
    }
}
