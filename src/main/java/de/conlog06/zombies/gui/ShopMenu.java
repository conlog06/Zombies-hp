package de.conlog06.zombies.gui;

import de.conlog06.zombies.ZombiesPlugin;
import de.conlog06.zombies.game.GameInstance;
import de.conlog06.zombies.game.GamePlayer;
import de.conlog06.zombies.player.Perk;
import de.conlog06.zombies.player.Weapon;
import de.conlog06.zombies.util.Items;
import de.conlog06.zombies.util.Keys;
import de.conlog06.zombies.util.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Shop mit Waffen (Slots 10-16) und Perks (Slots 28-31).
 */
public class ShopMenu implements InventoryHolder {

    private static final Weapon[] WEAPONS = {
            Weapon.PISTOL, Weapon.SMG, Weapon.RIFLE, Weapon.SHOTGUN, Weapon.SNIPER, Weapon.RAILGUN
    };
    private static final int[] WEAPON_SLOTS = {10, 11, 12, 13, 14, 15};
    private static final int[] PERK_SLOTS = {28, 29, 30, 31};

    private final ZombiesPlugin plugin;
    private final GameInstance game;
    private final GamePlayer gamePlayer;
    private final Inventory inventory;

    public ShopMenu(ZombiesPlugin plugin, GameInstance game, GamePlayer gamePlayer) {
        this.plugin = plugin;
        this.game = game;
        this.gamePlayer = gamePlayer;
        this.inventory = Bukkit.createInventory(this, 54, Messages.parse("<dark_gray>Zombies <gray>» <gold>Shop"));
        build();
    }

    private void build() {
        ItemStack filler = Items.create(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray>", null);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }

        ItemStack weaponHeader = Items.create(Material.IRON_SWORD, "<gold><bold>Waffen",
                List.of("<gray>Kaufe bessere Waffen mit Gold."));
        inventory.setItem(4, weaponHeader);

        for (int i = 0; i < WEAPONS.length && i < WEAPON_SLOTS.length; i++) {
            Weapon weapon = WEAPONS[i];
            inventory.setItem(WEAPON_SLOTS[i], weapon.createShopItem(gamePlayer.getWeapon() == weapon));
        }

        ItemStack perkHeader = Items.create(Material.BREWING_STAND, "<light_purple><bold>Perks",
                List.of("<gray>Dauerhafte Verbesserungen."));
        inventory.setItem(22, perkHeader);

        Perk[] perks = Perk.values();
        for (int i = 0; i < perks.length && i < PERK_SLOTS.length; i++) {
            inventory.setItem(PERK_SLOTS[i], perks[i].createShopItem(gamePlayer.hasPerk(perks[i])));
        }

        inventory.setItem(49, Items.create(Material.GOLD_INGOT, "<gold>Dein Gold: <yellow>" + gamePlayer.getGold(),
                List.of("<gray>Toete Zombies, um Gold zu verdienen.")));
        inventory.setItem(53, Items.menuItem("close", Material.BARRIER, "<red>Schliessen", null));
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public void handleClick(Player player, int slot) {
        if (slot < 0 || slot >= inventory.getSize()) {
            return;
        }
        ItemStack item = inventory.getItem(slot);
        if (item == null) {
            return;
        }
        String menuId = Items.read(item, Keys.MENU);
        if ("close".equals(menuId)) {
            player.closeInventory();
            return;
        }
        String weaponId = Items.read(item, Keys.WEAPON);
        if (weaponId != null) {
            Weapon weapon = Weapon.fromId(weaponId);
            if (weapon == null) {
                return;
            }
            if (game.buyWeapon(gamePlayer, weapon)) {
                player.closeInventory();
                new ShopMenu(plugin, game, gamePlayer).open(player);
            }
            return;
        }
        String perkId = Items.read(item, Keys.PERK);
        if (perkId != null) {
            Perk perk = Perk.fromId(perkId);
            if (perk == null) {
                return;
            }
            if (game.buyPerk(gamePlayer, perk)) {
                player.closeInventory();
                new ShopMenu(plugin, game, gamePlayer).open(player);
            }
        }
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
