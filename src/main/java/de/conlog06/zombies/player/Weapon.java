package de.conlog06.zombies.player;

import de.conlog06.zombies.util.Items;
import de.conlog06.zombies.util.Keys;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Schusswaffen und das Messer. Schusswaffen werden per Rechtsklick abgefeuert.
 */
public enum Weapon {

    KNIFE("knife", "Messer", Material.STONE_SWORD, 6.0, 0.0, 10, 0, 1, 0.0, 0.0, true),
    PISTOL("pistol", "Pistole", Material.WOODEN_HOE, 7.0, 30.0, 12, 500, 1, 0.0, 0.15, false),
    SMG("smg", "Maschinenpistole", Material.STONE_HOE, 5.0, 22.0, 5, 1500, 1, 0.03, 0.08, false),
    RIFLE("rifle", "Sturmgewehr", Material.IRON_HOE, 10.0, 40.0, 12, 3000, 1, 0.01, 0.12, false),
    SHOTGUN("shotgun", "Schrotflinte", Material.GOLDEN_HOE, 5.0, 15.0, 30, 2500, 5, 0.12, 0.25, false),
    SNIPER("sniper", "Scharfschuetze", Material.DIAMOND_HOE, 26.0, 70.0, 40, 4500, 1, 0.0, 0.2, false),
    RAILGUN("railgun", "Railgun", Material.NETHERITE_HOE, 50.0, 80.0, 60, 9000, 1, 0.0, 0.4, false);

    private final String id;
    private final String display;
    private final Material material;
    private final double damage;
    private final double range;
    private final int cooldownTicks;
    private final int cost;
    private final int pellets;
    private final double spread;
    private final double knockback;
    private final boolean melee;

    Weapon(String id, String display, Material material, double damage, double range, int cooldownTicks,
           int cost, int pellets, double spread, double knockback, boolean melee) {
        this.id = id;
        this.display = display;
        this.material = material;
        this.damage = damage;
        this.range = range;
        this.cooldownTicks = cooldownTicks;
        this.cost = cost;
        this.pellets = pellets;
        this.spread = spread;
        this.knockback = knockback;
        this.melee = melee;
    }

    public String getId() {
        return id;
    }

    public String getDisplay() {
        return display;
    }

    public Material getMaterial() {
        return material;
    }

    public double getDamage() {
        return damage;
    }

    public double getRange() {
        return range;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public int getCost() {
        return cost;
    }

    public int getPellets() {
        return pellets;
    }

    public double getSpread() {
        return spread;
    }

    public double getKnockback() {
        return knockback;
    }

    public boolean isMelee() {
        return melee;
    }

    public static Weapon fromId(String id) {
        for (Weapon weapon : values()) {
            if (weapon.id.equalsIgnoreCase(id)) {
                return weapon;
            }
        }
        return null;
    }

    public ItemStack createItem() {
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>Schaden: <red>" + format(damage));
        if (!melee) {
            lore.add("<dark_gray>Reichweite: <white>" + (int) range + " Bloecke");
            lore.add("<dark_gray>Nachladezeit: <white>" + String.format("%.1f", cooldownTicks / 20.0) + "s");
            if (pellets > 1) {
                lore.add("<dark_gray>Schrot: <white>" + pellets + " Projektile");
            }
        }
        lore.add("");
        lore.add(melee ? "<gray>Linksklick zum Zuschlagen" : "<gray>Rechtsklick zum Schiessen");
        ItemStack stack = Items.create(material, "<gold><bold>" + display, lore);
        return Items.tag(stack, Keys.WEAPON, id);
    }

    public ItemStack createShopItem(boolean owned) {
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>Schaden: <red>" + format(damage));
        if (!melee) {
            lore.add("<dark_gray>Reichweite: <white>" + (int) range + " Bloecke");
            lore.add("<dark_gray>Nachladezeit: <white>" + String.format("%.1f", cooldownTicks / 20.0) + "s");
            if (pellets > 1) {
                lore.add("<dark_gray>Schrot: <white>" + pellets + " Projektile");
            }
        }
        lore.add("");
        if (owned) {
            lore.add("<green>» Im Einsatz");
        } else {
            lore.add("<gold>Preis: <yellow>" + cost + " Gold");
            lore.add("<yellow>Klicken zum Kaufen");
        }
        return Items.create(material, (owned ? "<green>" : "<gold>") + "<bold>" + display, lore);
    }

    private static String format(double value) {
        return value == Math.floor(value) ? String.valueOf((int) value) : String.format("%.1f", value);
    }

    public org.bukkit.Sound getSound() {
        return switch (this) {
            case PISTOL -> org.bukkit.Sound.ENTITY_BLAZE_SHOOT;
            case SMG -> org.bukkit.Sound.ENTITY_BLAZE_SHOOT;
            case RIFLE -> org.bukkit.Sound.ENTITY_BLAZE_SHOOT;
            case SHOTGUN -> org.bukkit.Sound.ENTITY_GENERIC_EXPLODE;
            case SNIPER -> org.bukkit.Sound.ENTITY_LIGHTNING_BOLT_THUNDER;
            case RAILGUN -> org.bukkit.Sound.ENTITY_WARDEN_SONIC_BOOM;
            default -> org.bukkit.Sound.ENTITY_PLAYER_ATTACK_SWEEP;
        };
    }

    public float getSoundPitch() {
        return switch (this) {
            case PISTOL -> 1.9f;
            case SMG -> 1.6f;
            case RIFLE -> 1.2f;
            case SHOTGUN -> 1.7f;
            case SNIPER -> 2.0f;
            case RAILGUN -> 0.6f;
            default -> 1.0f;
        };
    }
}
