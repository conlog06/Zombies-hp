package de.conlog06.zombies.util;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * Alle PersistentDataContainer-Keys des Plugins.
 */
public final class Keys {

    public static NamespacedKey GAME;
    public static NamespacedKey TYPE;
    public static NamespacedKey WEAPON;
    public static NamespacedKey MENU;
    public static NamespacedKey PERK;

    private Keys() {
    }

    public static void init(Plugin plugin) {
        GAME = new NamespacedKey(plugin, "game");
        TYPE = new NamespacedKey(plugin, "type");
        WEAPON = new NamespacedKey(plugin, "weapon");
        MENU = new NamespacedKey(plugin, "menu");
        PERK = new NamespacedKey(plugin, "perk");
    }
}
