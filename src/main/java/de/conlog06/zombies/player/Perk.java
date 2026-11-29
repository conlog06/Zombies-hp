package de.conlog06.zombies.player;

import de.conlog06.zombies.util.Items;
import de.conlog06.zombies.util.Keys;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Kaufbare Perks aus dem Shop.
 */
public enum Perk {

    JUGGERNOG("juggernog", "Juggernog", Material.APPLE, 2500, "<red>+4 Herzen",
            "<gray>Erhoeht deine maximale Lebensenergie."),
    SPEED_COLA("speed_cola", "Speed Cola", Material.SUGAR, 2000, "<aqua>-35% Nachladezeit",
            "<gray>Deine Waffen laden deutlich schneller nach."),
    QUICK_REVIVE("quick_revive", "Quick Revive", Material.GOLDEN_APPLE, 1500, "<green>Schnellere Wiederbelebung",
            "<gray>Du belebst Teammitglieder schneller wieder", "<gray>und kannst dich einmal selbst wiederbeleben."),
    STAMIN_UP("stamin_up", "Stamin-Up", Material.FEATHER, 2000, "<white>Dauerhaft Speed I",
            "<gray>Du bist schneller unterwegs als die Zombies.");

    private final String id;
    private final String display;
    private final Material icon;
    private final int cost;
    private final String shortEffect;
    private final List<String> lore = new ArrayList<>();

    Perk(String id, String display, Material icon, int cost, String shortEffect, String... lore) {
        this.id = id;
        this.display = display;
        this.icon = icon;
        this.cost = cost;
        this.shortEffect = shortEffect;
        for (String line : lore) {
            this.lore.add(line);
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

    public int getCost() {
        return cost;
    }

    public String getShortEffect() {
        return shortEffect;
    }

    public static Perk fromId(String id) {
        for (Perk perk : values()) {
            if (perk.id.equalsIgnoreCase(id)) {
                return perk;
            }
        }
        return null;
    }

    public ItemStack createShopItem(boolean owned) {
        List<String> itemLore = new ArrayList<>(lore);
        itemLore.add("");
        itemLore.add("<gray>Effekt: " + shortEffect);
        itemLore.add("");
        if (owned) {
            itemLore.add("<green>» Bereits gekauft");
        } else {
            itemLore.add("<gold>Preis: <yellow>" + cost + " Gold");
            itemLore.add("<yellow>Klicken zum Kaufen");
        }
        ItemStack stack = Items.create(icon, "<light_purple><bold>" + display, itemLore);
        return Items.tag(stack, Keys.PERK, id);
    }
}
