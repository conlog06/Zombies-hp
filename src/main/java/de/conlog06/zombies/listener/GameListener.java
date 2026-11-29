package de.conlog06.zombies.listener;

import de.conlog06.zombies.ZombiesPlugin;
import de.conlog06.zombies.game.GameInstance;
import de.conlog06.zombies.game.GameManager;
import de.conlog06.zombies.game.GamePlayer;
import de.conlog06.zombies.gui.ClassMenu;
import de.conlog06.zombies.gui.ShopMenu;
import de.conlog06.zombies.player.Weapon;
import de.conlog06.zombies.util.Items;
import de.conlog06.zombies.util.Keys;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Haelt Spieler waehrend einer Partie unter Kontrolle und leitet Schaden,
 * Kills, Interaktionen und Menues an die Spiele weiter.
 */
public class GameListener implements Listener {

    private final ZombiesPlugin plugin;
    private final GameManager manager;

    public GameListener(ZombiesPlugin plugin) {
        this.plugin = plugin;
        this.manager = plugin.getGameManager();
    }

    // ------------------------------------------------------------------
    // Schaden
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        GameInstance game = manager.get(player);
        if (game == null) {
            return;
        }
        GamePlayer gamePlayer = game.getGamePlayer(player);
        if (gamePlayer == null) {
            return;
        }
        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            event.setCancelled(true);
            game.voidRescue(gamePlayer);
            return;
        }
        if (game.getState() != de.conlog06.zombies.game.GameState.RUNNING) {
            event.setCancelled(true);
            return;
        }
        if (gamePlayer.isDowned() || gamePlayer.isEliminated()) {
            event.setCancelled(true);
            return;
        }
        if (event.getFinalDamage() >= player.getHealth()) {
            event.setCancelled(true);
            game.downPlayer(gamePlayer);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player victim && event.getDamager() instanceof Player damager) {
            GameInstance victimGame = manager.get(victim);
            if (victimGame != null && victimGame == manager.get(damager)) {
                event.setCancelled(true);
            }
            return;
        }
        if (!(event.getEntity() instanceof Zombie zombie)) {
            return;
        }
        GameInstance game = manager.byZombie(zombie);
        if (game == null) {
            return;
        }
        if (event.getDamager() instanceof Player player) {
            GameInstance playerGame = manager.get(player);
            if (playerGame != game) {
                return;
            }
            GamePlayer gamePlayer = game.getGamePlayer(player);
            if (gamePlayer == null) {
                return;
            }
            ItemStack item = player.getInventory().getItemInMainHand();
            String weaponId = Items.read(item, Keys.WEAPON);
            if (weaponId != null) {
                Weapon weapon = Weapon.fromId(weaponId);
                if (weapon != null && weapon.isMelee()) {
                    event.setDamage(weapon.getDamage() * gamePlayer.getPlayerClass().getDamageMultiplier());
                }
            }
        }
        Bukkit.getScheduler().runTask(plugin, () -> game.updateZombieName(zombie));
    }

    @EventHandler
    public void onTarget(EntityTargetLivingEntityEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)) {
            return;
        }
        GameInstance game = manager.byZombie(zombie);
        if (game == null) {
            return;
        }
        if (!(event.getTarget() instanceof Player player)) {
            if (event.getTarget() != null) {
                event.setCancelled(true);
            }
            return;
        }
        GamePlayer gamePlayer = game.getGamePlayer(player);
        if (gamePlayer == null || !gamePlayer.isAlive()) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Tod
    // ------------------------------------------------------------------

    @EventHandler
    public void onZombieDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)) {
            return;
        }
        GameInstance game = manager.byZombie(zombie);
        if (game == null) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
        game.onZombieDeath(zombie, zombie.getKiller());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        GameInstance game = manager.get(player);
        if (game == null) {
            return;
        }
        event.deathMessage(Component.empty());
        Bukkit.getScheduler().runTask(plugin, () -> {
            GamePlayer gamePlayer = game.getGamePlayer(player);
            if (gamePlayer != null) {
                game.forceEliminate(gamePlayer);
            }
        });
    }

    // ------------------------------------------------------------------
    // Interaktionen
    // ------------------------------------------------------------------

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        GameInstance game = manager.get(player);
        if (game == null) {
            return;
        }
        GamePlayer gamePlayer = game.getGamePlayer(player);
        if (gamePlayer == null) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null || item.getType() == Material.AIR) {
            return;
        }
        String menuId = Items.read(item, Keys.MENU);
        if (menuId != null) {
            event.setCancelled(true);
            switch (menuId) {
                case "shop" -> game.openShop(player);
                case "class" -> game.openClasses(player);
                case "leave" -> game.leave(player, true);
                default -> {
                }
            }
            return;
        }
        String weaponId = Items.read(item, Keys.WEAPON);
        if (weaponId != null) {
            Weapon weapon = Weapon.fromId(weaponId);
            if (weapon != null && !weapon.isMelee()) {
                event.setCancelled(true);
                game.fireWeapon(player, gamePlayer, weapon);
            }
        }
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (!(event.getRightClicked() instanceof Player target)) {
            return;
        }
        Player clicker = event.getPlayer();
        GameInstance game = manager.get(clicker);
        if (game == null || manager.get(target) != game) {
            return;
        }
        GamePlayer targetPlayer = game.getGamePlayer(target);
        GamePlayer clickerPlayer = game.getGamePlayer(clicker);
        if (targetPlayer == null || clickerPlayer == null) {
            return;
        }
        if (!targetPlayer.isDowned()) {
            return;
        }
        event.setCancelled(true);
        game.startRevive(targetPlayer, clickerPlayer);
    }

    // ------------------------------------------------------------------
    // Schutz
    // ------------------------------------------------------------------

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        if (manager.get(event.getPlayer()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        if (manager.get(event.getPlayer()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (manager.get(event.getPlayer()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player && manager.get(player) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (manager.get(event.getPlayer()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof ShopMenu shopMenu) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player && event.getRawSlot() < event.getView().getTopInventory().getSize()) {
                shopMenu.handleClick(player, event.getRawSlot());
            }
            return;
        }
        if (holder instanceof ClassMenu classMenu) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player && event.getRawSlot() < event.getView().getTopInventory().getSize()) {
                classMenu.handleClick(player, event.getRawSlot());
            }
            return;
        }
        if (event.getWhoClicked() instanceof Player player && manager.get(player) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        GameInstance game = manager.get(event.getPlayer());
        if (game != null) {
            game.leave(event.getPlayer(), true);
        }
    }
}
