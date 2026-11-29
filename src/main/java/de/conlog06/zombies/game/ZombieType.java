package de.conlog06.zombies.game;

import de.conlog06.zombies.util.Items;
import de.conlog06.zombies.util.Keys;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Zombie-Typen mit eigenen Werten, Ausruestung und Gold-Belohnung.
 */
public enum ZombieType {

    WALKER("Walker", "walker", 1.0, 0.23, 3.0, 20, 1, 6, null),
    RUNNER("Runner", "runner", 0.6, 0.32, 2.5, 25, 3, 4, Material.LEATHER_BOOTS),
    BRUTE("Brute", "brute", 2.8, 0.19, 5.0, 60, 5, 3, Material.IRON_CHESTPLATE),
    BOMBER("Bomber", "bomber", 1.3, 0.22, 4.0, 40, 7, 2, Material.LEATHER_CHESTPLATE),
    BOSS("Boss", "boss", 12.0, 0.22, 9.0, 500, 5, 0, Material.DIAMOND_CHESTPLATE);

    private final String display;
    private final String id;
    private final double healthMultiplier;
    private final double speed;
    private final double damage;
    private final int gold;
    private final int minRound;
    private final int weight;
    private final Material icon;

    ZombieType(String display, String id, double healthMultiplier, double speed, double damage,
               int gold, int minRound, int weight, Material icon) {
        this.display = display;
        this.id = id;
        this.healthMultiplier = healthMultiplier;
        this.speed = speed;
        this.damage = damage;
        this.gold = gold;
        this.minRound = minRound;
        this.weight = weight;
        this.icon = icon;
    }

    public String getDisplay() {
        return display;
    }

    public String getId() {
        return id;
    }

    public double getHealthMultiplier() {
        return healthMultiplier;
    }

    public double getSpeed() {
        return speed;
    }

    public double getDamage() {
        return damage;
    }

    public int getGold() {
        return gold;
    }

    public int getMinRound() {
        return minRound;
    }

    public int getWeight() {
        return weight;
    }

    public boolean isBoss() {
        return this == BOSS;
    }

    public static ZombieType fromId(String id) {
        for (ZombieType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return WALKER;
    }

    public static ZombieType read(Zombie zombie) {
        String id = Items.read(zombie, Keys.TYPE);
        return id == null ? WALKER : fromId(id);
    }

    /**
     * Waehlt einen passenden Typ fuer die aktuelle Runde (ohne Boss).
     */
    public static ZombieType pick(Random random, int round) {
        List<ZombieType> pool = new ArrayList<>();
        int totalWeight = 0;
        for (ZombieType type : values()) {
            if (type == BOSS || round < type.minRound) {
                continue;
            }
            for (int i = 0; i < type.weight; i++) {
                pool.add(type);
            }
            totalWeight += type.weight;
        }
        if (pool.isEmpty() || totalWeight == 0) {
            return WALKER;
        }
        return pool.get(random.nextInt(pool.size()));
    }

    /**
     * Ruestet den Zombie passend zum Typ aus.
     */
    public void equip(Zombie zombie) {
        zombie.getEquipment().clear();
        switch (this) {
            case WALKER -> {
            }
            case RUNNER -> {
                zombie.getEquipment().setBoots(new ItemStack(Material.LEATHER_BOOTS));
                zombie.getEquipment().setItemInMainHand(new ItemStack(Material.WOODEN_SWORD));
            }
            case BRUTE -> {
                zombie.getEquipment().setHelmet(new ItemStack(Material.IRON_HELMET));
                zombie.getEquipment().setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
                zombie.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_AXE));
            }
            case BOMBER -> {
                zombie.getEquipment().setChestplate(colored(Material.LEATHER_CHESTPLATE, Color.RED));
                zombie.getEquipment().setItemInMainHand(new ItemStack(Material.TNT));
            }
            case BOSS -> {
                zombie.getEquipment().setHelmet(new ItemStack(Material.DIAMOND_HELMET));
                zombie.getEquipment().setChestplate(new ItemStack(Material.DIAMOND_CHESTPLATE));
                zombie.getEquipment().setLeggings(new ItemStack(Material.DIAMOND_LEGGINGS));
                zombie.getEquipment().setBoots(new ItemStack(Material.DIAMOND_BOOTS));
                zombie.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_SWORD));
            }
        }
        zombie.getEquipment().setHelmetDropChance(0f);
        zombie.getEquipment().setChestplateDropChance(0f);
        zombie.getEquipment().setLeggingsDropChance(0f);
        zombie.getEquipment().setBootsDropChance(0f);
        zombie.getEquipment().setItemInMainHandDropChance(0f);
        zombie.getEquipment().setItemInOffHandDropChance(0f);
    }

    private static ItemStack colored(Material material, Color color) {
        ItemStack stack = new ItemStack(material);
        if (stack.getItemMeta() instanceof LeatherArmorMeta meta) {
            meta.setColor(color);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    /**
     * Setzt Lebenspunkte, Tempo und Schaden abhaengig von der Runde.
     */
    public void prepare(Zombie zombie, double baseHealth, double healthPerRound, int round) {
        double health = baseHealth * healthMultiplier * (1.0 + (round - 1) * healthPerRound);
        AttributeInstance maxHealth = zombie.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(health);
        }
        zombie.setHealth(Math.max(1.0, health));

        AttributeInstance movement = zombie.getAttribute(Attribute.MOVEMENT_SPEED);
        if (movement != null) {
            movement.setBaseValue(speed);
        }
        AttributeInstance attack = zombie.getAttribute(Attribute.ATTACK_DAMAGE);
        if (attack != null) {
            attack.setBaseValue(damage * (1.0 + Math.min(1.5, (round - 1) * 0.04)));
        }
        AttributeInstance follow = zombie.getAttribute(Attribute.FOLLOW_RANGE);
        if (follow != null) {
            follow.setBaseValue(64.0);
        }
        AttributeInstance knockback = zombie.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            knockback.setBaseValue(this == BRUTE || this == BOSS ? 0.7 : 0.0);
        }
        if (this == BOSS) {
            AttributeInstance scale = zombie.getAttribute(Attribute.SCALE);
            if (scale != null) {
                scale.setBaseValue(1.9);
            }
            zombie.setGlowing(true);
        }
        zombie.setCustomNameVisible(true);
        zombie.customName(nameFor(zombie));
    }

    public net.kyori.adventure.text.Component nameFor(Zombie zombie) {
        String color = switch (this) {
            case WALKER -> "<gray>";
            case RUNNER -> "<yellow>";
            case BRUTE -> "<dark_red>";
            case BOMBER -> "<red>";
            case BOSS -> "<dark_purple><bold>";
        };
        int health = (int) Math.ceil(Math.max(0.0, zombie.getHealth()));
        return de.conlog06.zombies.util.Messages.parse(color + display + " <dark_gray>| <white>" + health + " <red>❤");
    }
}
