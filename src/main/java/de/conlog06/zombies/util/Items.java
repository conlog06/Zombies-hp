package de.conlog06.zombies.util;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Hilfsmethoden zum Erstellen und Markieren von Items.
 */
public final class Items {

    private Items() {
    }

    public static ItemStack create(Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Messages.parse(name));
            if (lore != null && !lore.isEmpty()) {
                List<Component> components = new ArrayList<>();
                for (String line : lore) {
                    components.add(Messages.parse(line));
                }
                meta.lore(components);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
            meta.setUnbreakable(true);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static ItemStack menuItem(String id, Material material, String name, List<String> lore) {
        ItemStack stack = create(material, name, lore);
        return tag(stack, Keys.MENU, id);
    }

    public static ItemStack tag(ItemStack stack, NamespacedKey key, String value) {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, value);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static String read(ItemStack stack, NamespacedKey key) {
        if (stack == null || stack.getType() == Material.AIR) {
            return null;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return null;
        }
        PersistentDataContainer container = meta.getPersistentDataContainer();
        return container.get(key, PersistentDataType.STRING);
    }

    public static String read(org.bukkit.entity.Entity entity, NamespacedKey key) {
        return entity.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }
}
