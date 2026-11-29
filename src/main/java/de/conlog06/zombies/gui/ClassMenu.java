package de.conlog06.zombies.gui;

import de.conlog06.zombies.ZombiesPlugin;
import de.conlog06.zombies.game.GameInstance;
import de.conlog06.zombies.game.GamePlayer;
import de.conlog06.zombies.player.PlayerClass;
import de.conlog06.zombies.util.Items;
import de.conlog06.zombies.util.Keys;
import de.conlog06.zombies.util.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Klassenauswahl in der Lobby.
 */
public class ClassMenu implements InventoryHolder {

    private static final int[] SLOTS = {11, 12, 14, 15};

    private final GameInstance game;
    private final GamePlayer gamePlayer;
    private final Inventory inventory;

    public ClassMenu(ZombiesPlugin plugin, GameInstance game, GamePlayer gamePlayer) {
        this.game = game;
        this.gamePlayer = gamePlayer;
        this.inventory = Bukkit.createInventory(this, 27, Messages.parse("<dark_gray>Klasse waehlen"));
        build();
    }

    private void build() {
        ItemStack filler = Items.create(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray>", null);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
        PlayerClass[] classes = PlayerClass.values();
        for (int i = 0; i < classes.length && i < SLOTS.length; i++) {
            PlayerClass playerClass = classes[i];
            ItemStack icon = playerClass.createIcon(gamePlayer.getPlayerClass());
            Items.tag(icon, Keys.MENU, "class_" + playerClass.getId());
            inventory.setItem(SLOTS[i], icon);
        }
        inventory.setItem(22, Items.create(Material.BOOK, "<yellow>Info",
                List.of("<gray>Deine Klasse bestimmt Startwaffe", "<gray>und passive Boni.")));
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
        if (menuId == null || !menuId.startsWith("class_")) {
            return;
        }
        PlayerClass playerClass = PlayerClass.fromId(menuId.substring("class_".length()));
        gamePlayer.setPlayerClass(playerClass);
        player.closeInventory();
        Messages.send(player, "Klasse gewaehlt: <aqua>" + playerClass.getDisplay());
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);
        game.updateLobbyItem(player);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
