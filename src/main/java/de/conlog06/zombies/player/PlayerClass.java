package de.conlog06.zombies.player;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Spielklassen mit Startwaffe und passiven Boni.
 */
public enum PlayerClass {

    SOLDIER("soldier", "Soldat", Material.IRON_SWORD, Weapon.RIFLE, 0, 1.10, 1.0,
            "<gray>Allrounder mit Sturmgewehr.", "<green>+10% Waffenschaden"),
    TANK("tank", "Tank", Material.SHIELD, Weapon.SHOTGUN, 6, 0.90, 1.0,
            "<gray>Haelt viel aus, kaempft auf kurze Distanz.", "<green>+6 Herzen", "<red>-10% Waffenschaden"),
    MEDIC("medic", "Medic", Material.GOLDEN_APPLE, Weapon.PISTOL, 2, 0.95, 2.0,
            "<gray>Unterstuetzt das Team.", "<green>Heilt Verbündete in der Naehe", "<green>2x schnellere Wiederbelebung"),
    SNIPER("sniper", "Sniper", Material.BOW, Weapon.SNIPER, -2, 1.15, 1.0,
            "<gray>Toetet Gegner auf Distanz.", "<green>+15% Waffenschaden", "<red>-2 Herzen");

    private final String id;
    private final String display;
    private final Material icon;
    private final Weapon weapon;
    private final int bonusHealth;
    private final double damageMultiplier;
    private final double reviveMultiplier;
    private final List<String> description = new ArrayList<>();

    PlayerClass(String id, String display, Material icon, Weapon weapon, int bonusHealth,
                double damageMultiplier, double reviveMultiplier, String... description) {
        this.id = id;
        this.display = display;
        this.icon = icon;
        this.weapon = weapon;
        this.bonusHealth = bonusHealth;
        this.damageMultiplier = damageMultiplier;
        this.reviveMultiplier = reviveMultiplier;
        for (String line : description) {
            this.description.add(line);
        }
    }

    public String getId() {
        return id;
    }

    public String getDisplay() {
        return display;
    }

    public Material getIcon() {
        return icon;
    }

    public Weapon getWeapon() {
        return weapon;
    }

    public int getBonusHealth() {
        return bonusHealth;
    }

    public double getDamageMultiplier() {
        return damageMultiplier;
    }

    public double getReviveMultiplier() {
        return reviveMultiplier;
    }

    public static PlayerClass fromId(String id) {
        for (PlayerClass playerClass : values()) {
            if (playerClass.id.equalsIgnoreCase(id)) {
                return playerClass;
            }
        }
        return SOLDIER;
    }

    public ItemStack createIcon(PlayerClass selected) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add("<dark_gray>Startwaffe: <white>" + weapon.getDisplay());
        lore.add("");
        if (this == selected) {
            lore.add("<green>» Ausgewaehlt");
        } else {
            lore.add("<yellow>Klicken zum Auswaehlen");
        }
        return de.conlog06.zombies.util.Items.create(icon, "<aqua><bold>" + display, lore);
    }
}
