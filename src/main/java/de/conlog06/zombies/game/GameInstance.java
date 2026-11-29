package de.conlog06.zombies.game;

import de.conlog06.zombies.ZombiesPlugin;
import de.conlog06.zombies.arena.Arena;
import de.conlog06.zombies.combat.Guns;
import de.conlog06.zombies.gui.ClassMenu;
import de.conlog06.zombies.gui.ShopMenu;
import de.conlog06.zombies.player.Perk;
import de.conlog06.zombies.player.PlayerClass;
import de.conlog06.zombies.player.Weapon;
import de.conlog06.zombies.util.Items;
import de.conlog06.zombies.util.Keys;
import de.conlog06.zombies.util.Messages;
import de.conlog06.zombies.util.PlayerSnapshot;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Eine laufende Partie auf einer Arena. Kapselt Lobby, Runden, Wellen,
 * Gold, Shop, Niedergeschlagen-Status und das Spielende.
 */
public class GameInstance {

    private final ZombiesPlugin plugin;
    private final Arena arena;
    private final UUID id = UUID.randomUUID();
    private final Map<UUID, GamePlayer> players = new LinkedHashMap<>();
    private final Set<Zombie> zombies = new HashSet<>();
    private final Map<UUID, ReviveJob> reviveJobs = new LinkedHashMap<>();
    private final Random random = new Random();
    private final BossBar bossBar;

    private final int maxRounds;
    private final int startGold;
    private final int bossEvery;
    private final double baseHealth;
    private final double healthPerRound;
    private final double bomberDamage;
    private final long bleedoutMillis;
    private final int reviveSeconds;
    private final int roundGold;
    private final int roundGoldPerRound;
    private final int countdownSeconds;
    private final int roundBreakSeconds;

    private GameState state = GameState.WAITING;
    private int round;
    private int toSpawn;
    private int spawnedThisRound;
    private int totalThisRound;
    private int countdown = -1;
    private int breakTicks = -1;
    private int tickCounter;
    private boolean bossSpawned;
    private boolean closed;
    private BukkitTask tickTask;
    private BukkitTask spawnTask;

    public GameInstance(ZombiesPlugin plugin, Arena arena) {
        this.plugin = plugin;
        this.arena = arena;
        this.maxRounds = plugin.getConfig().getInt("settings.max-rounds", 20);
        this.startGold = plugin.getConfig().getInt("settings.start-gold", 500);
        this.bossEvery = Math.max(1, plugin.getConfig().getInt("settings.boss-every-rounds", 5));
        this.baseHealth = plugin.getConfig().getDouble("settings.base-health", 20.0);
        this.healthPerRound = plugin.getConfig().getDouble("settings.health-per-round", 0.16);
        this.bomberDamage = plugin.getConfig().getDouble("settings.bomber-explosion-damage", 6.0);
        this.bleedoutMillis = plugin.getConfig().getInt("settings.bleedout-seconds", 30) * 1000L;
        this.reviveSeconds = plugin.getConfig().getInt("settings.revive-seconds", 3);
        this.roundGold = plugin.getConfig().getInt("settings.round-gold", 60);
        this.roundGoldPerRound = plugin.getConfig().getInt("settings.round-gold-per-round", 15);
        this.countdownSeconds = plugin.getConfig().getInt("settings.countdown-seconds", 20);
        this.roundBreakSeconds = plugin.getConfig().getInt("settings.round-break-seconds", 10);
        this.bossBar = BossBar.bossBar(Messages.parse("<red>Warte auf Spieler ..."), 1.0f,
                BossBar.Color.RED, BossBar.Overlay.PROGRESS);
        this.tickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public UUID getId() {
        return id;
    }

    public ZombiesPlugin getPlugin() {
        return plugin;
    }

    public Arena getArena() {
        return arena;
    }

    public GameState getState() {
        return state;
    }

    public int getRound() {
        return round;
    }

    public int getMaxRounds() {
        return maxRounds;
    }

    public Map<UUID, GamePlayer> getPlayers() {
        return players;
    }

    public boolean hasPlayers() {
        return !players.isEmpty();
    }

    public GamePlayer getGamePlayer(Player player) {
        return players.get(player.getUniqueId());
    }

    public boolean isZombie(Entity entity) {
        String value = Items.read(entity, Keys.GAME);
        return value != null && value.equals(id.toString());
    }

    // ------------------------------------------------------------------
    // Beitreten / Verlassen
    // ------------------------------------------------------------------

    public void join(Player player) {
        if (state != GameState.WAITING) {
            Messages.send(player, "In dieser Arena laeuft bereits eine Partie.");
            return;
        }
        if (players.containsKey(player.getUniqueId())) {
            return;
        }
        if (players.size() >= arena.getMaxPlayers()) {
            Messages.send(player, "Diese Arena ist bereits voll.");
            return;
        }
        if (!arena.isReady()) {
            Messages.send(player, "Diese Arena ist noch nicht fertig eingerichtet: <white>" + arena.describeMissing());
            return;
        }

        PlayerSnapshot snapshot = new PlayerSnapshot(player);
        GamePlayer gamePlayer = new GamePlayer(player, this, snapshot, startGold);
        players.put(player.getUniqueId(), gamePlayer);
        plugin.getGameManager().bind(player, this);

        player.teleport(arena.getLobby());
        player.setGameMode(GameMode.ADVENTURE);
        player.setInvulnerable(true);
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.setWalkSpeed(0.2f);
        clearEffects(player);
        player.getInventory().clear();
        player.getInventory().setHeldItemSlot(0);
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(20.0);
        }
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.getInventory().setItem(0, Items.menuItem("class", Material.COMPASS,
                "<aqua>Klasse waehlen", List.of("<gray>Rechtsklick zum Oeffnen")));
        player.getInventory().setItem(8, Items.menuItem("leave", Material.RED_BED,
                "<red>Spiel verlassen", List.of("<gray>Rechtsklick")));
        player.updateInventory();

        gamePlayer.setSidebar(new Sidebar(player, Messages.parse("<gold><bold>ZOMBIES")));
        player.showBossBar(bossBar);
        broadcast("<yellow>" + player.getName() + " <gray>ist beigetreten. <dark_gray>(" + players.size()
                + "<gray>/" + arena.getMaxPlayers() + ")");
        Messages.title(player, "<gold><bold>ZOMBIES", "<gray>" + arena.getDisplayName(), 5, 30, 10);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.4f);
        tryStartCountdown();
        updateSidebars();
    }

    public void leave(Player player, boolean restore) {
        GamePlayer gamePlayer = players.remove(player.getUniqueId());
        if (gamePlayer == null) {
            return;
        }
        plugin.getGameManager().unbind(player);
        reviveJobs.remove(player.getUniqueId());
        reviveJobs.values().removeIf(job -> job.reviver().equals(player.getUniqueId()));
        player.hideBossBar(bossBar);
        if (restore) {
            gamePlayer.getSnapshot().restore(player);
        }
        broadcast("<yellow>" + player.getName() + " <gray>hat das Spiel verlassen.");
        if (state == GameState.WAITING && countdown > 0 && players.size() < arena.getMinPlayers()) {
            countdown = -1;
            broadcast("<yellow>Zu wenige Spieler - der Countdown wurde abgebrochen.");
        }
        if (state == GameState.RUNNING && players.isEmpty()) {
            finish(false, "Es sind keine Spieler mehr im Spiel.");
            return;
        }
        updateSidebars();
    }

    // ------------------------------------------------------------------
    // Ablauf
    // ------------------------------------------------------------------

    private void tryStartCountdown() {
        if (state != GameState.WAITING || countdown >= 0) {
            return;
        }
        if (players.size() < arena.getMinPlayers()) {
            return;
        }
        countdown = countdownSeconds;
        broadcast("<green>Genug Spieler! <gray>Das Spiel startet in <white>" + countdown + " <gray>Sekunden.");
    }

    private void tick() {
        if (closed || state == GameState.ENDING) {
            return;
        }
        tickCounter++;
        if (state == GameState.WAITING) {
            tickWaiting();
            updateSidebars();
            updateBossBar();
            return;
        }
        tickRunning();
    }

    private void tickWaiting() {
        if (countdown < 0) {
            return;
        }
        if (countdown > 0) {
            countdown--;
            if (countdown == 10 || countdown == 5 || countdown == 3 || countdown == 2 || countdown == 1) {
                broadcast("<yellow>Das Spiel startet in <white>" + countdown + "<yellow> ...");
                for (GamePlayer gamePlayer : players.values()) {
                    Player player = gamePlayer.getPlayer();
                    if (player != null) {
                        Messages.title(player, "<gold><bold>" + countdown, "<gray>Mach dich bereit!", 0, 15, 5);
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 1.2f);
                    }
                }
            }
        }
        if (countdown == 0) {
            startGame();
        }
    }

    private void startGame() {
        if (state != GameState.WAITING) {
            return;
        }
        countdown = -1;
        state = GameState.RUNNING;
        round = 0;
        int index = 0;
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getPlayer();
            if (player == null) {
                continue;
            }
            player.teleport(arena.playerSpawn(index++));
            player.setGameMode(GameMode.SURVIVAL);
            player.setInvulnerable(false);
            player.setFireTicks(0);
            player.setFallDistance(0);
            player.setFoodLevel(20);
            player.setWalkSpeed(0.2f);
            clearEffects(player);
            player.getInventory().clear();
            applyClass(gamePlayer);
            giveKit(gamePlayer);
            player.showBossBar(bossBar);
            Messages.title(player, "<gold><bold>LOS!", "<gray>Ueberlebt " + maxRounds + " Runden", 0, 30, 10);
            player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.8f, 1.1f);
        }
        broadcast("<green>Das Spiel beginnt! <gray>Ueberlebt insgesamt <white>" + maxRounds + " <gray>Runden.");
        updateSidebars();
        startRound();
    }

    public void forceStart() {
        if (state != GameState.WAITING) {
            return;
        }
        if (players.isEmpty()) {
            return;
        }
        countdown = 0;
        startGame();
    }

    private void applyClass(GamePlayer gamePlayer) {
        Player player = gamePlayer.getPlayer();
        if (player == null) {
            return;
        }
        refreshMaxHealth(gamePlayer);
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            player.setHealth(maxHealth.getValue());
        }
        if (gamePlayer.hasPerk(Perk.STAMIN_UP)) {
            applySpeed(gamePlayer);
        }
    }

    private void giveKit(GamePlayer gamePlayer) {
        Player player = gamePlayer.getPlayer();
        if (player == null) {
            return;
        }
        Weapon weapon = gamePlayer.getPlayerClass().getWeapon();
        gamePlayer.setWeapon(weapon);
        player.getInventory().setItem(0, weapon.createItem());
        player.getInventory().setItem(1, Weapon.KNIFE.createItem());
        player.getInventory().setItem(8, Items.menuItem("shop", Material.NETHER_STAR,
                "<gold>Shop", List.of("<gray>Rechtsklick zum Oeffnen")));
        player.getInventory().setHeldItemSlot(0);
        player.updateInventory();
    }

    private void startRound() {
        if (state != GameState.RUNNING) {
            return;
        }
        round++;
        if (round > maxRounds) {
            finish(true, "Alle Runden ueberlebt");
            return;
        }
        bossSpawned = false;
        breakTicks = -1;
        int base = plugin.getConfig().getInt("settings.zombie-base", 6);
        int perRound = plugin.getConfig().getInt("settings.zombie-per-round", 3);
        int perPlayer = plugin.getConfig().getInt("settings.zombie-per-player", 2);
        totalThisRound = base + (round - 1) * perRound + players.size() * perPlayer;
        toSpawn = totalThisRound;
        spawnedThisRound = 0;

        boolean bossRound = round % bossEvery == 0;
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getPlayer();
            if (player == null) {
                continue;
            }
            Messages.title(player, "<red><bold>RUNDE " + round,
                    bossRound ? "<dark_purple>Ein Boss erscheint!" : "<gray>" + totalThisRound + " Zombies",
                    5, 30, 10);
            player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 1.2f);
        }
        broadcast("<red><bold>Runde " + round + "<gray> beginnt! <white>" + totalThisRound
                + " <gray>Zombies" + (bossRound ? " <dark_purple>+ Boss" : "") + ".");
        startSpawnTask();
        updateSidebars();
        updateBossBar();
    }

    private void startSpawnTask() {
        if (spawnTask != null) {
            spawnTask.cancel();
        }
        int interval = Math.max(2, plugin.getConfig().getInt("settings.spawn-interval-ticks", 12));
        spawnTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (closed || state != GameState.RUNNING) {
                return;
            }
            if (toSpawn <= 0) {
                if (spawnTask != null) {
                    spawnTask.cancel();
                    spawnTask = null;
                }
                return;
            }
            spawnZombie();
            toSpawn--;
            spawnedThisRound++;
            updateBossBar();
        }, 20L, interval);
    }

    private void spawnZombie() {
        if (arena.getZombieSpawns().isEmpty()) {
            return;
        }
        Location spawn = arena.randomZombieSpawn(random);
        World world = spawn.getWorld();
        if (world == null) {
            return;
        }
        if (!spawn.getChunk().isLoaded()) {
            spawn.getChunk().load();
        }
        ZombieType type;
        if (round % bossEvery == 0 && !bossSpawned) {
            type = ZombieType.BOSS;
            bossSpawned = true;
        } else {
            type = ZombieType.pick(random, round);
        }
        ZombieType finalType = type;
        Zombie zombie = world.spawn(spawn, Zombie.class, created -> {
            created.setPersistent(true);
            created.setRemoveWhenFarAway(false);
            created.setShouldBurnInDay(false);
            created.setCanBreakDoors(false);
            created.setCanPickupItems(false);
            created.setBaby(finalType == ZombieType.RUNNER && random.nextInt(3) == 0);
            created.getPersistentDataContainer().set(Keys.GAME, PersistentDataType.STRING, id.toString());
            created.getPersistentDataContainer().set(Keys.TYPE, PersistentDataType.STRING, finalType.getId());
            finalType.prepare(created, baseHealth, healthPerRound, round);
            finalType.equip(created);
            Player target = nearestPlayer(spawn);
            if (target != null) {
                created.setTarget(target);
            }
        });
        zombies.add(zombie);
        world.spawnParticle(Particle.SMOKE, spawn.clone().add(0, 1, 0), 20, 0.4, 0.6, 0.4, 0.02);
        world.playSound(spawn, Sound.ENTITY_ZOMBIE_AMBIENT, 1.2f, type.isBoss() ? 0.5f : 0.8f);
    }

    private void tickRunning() {
        if (breakTicks > 0) {
            breakTicks--;
            if (breakTicks == 0) {
                startRound();
                return;
            }
            updateSidebars();
            updateBossBar();
            return;
        }
        zombies.removeIf(zombie -> !zombie.isValid() || zombie.isDead());
        if (tickCounter % 2 == 0) {
            retargetZombies();
        }
        if (tickCounter % 3 == 0) {
            medicAura();
        }
        handleDowned();
        handleRevives();
        updateSidebars();
        updateBossBar();
        checkRoundComplete();
    }

    private void retargetZombies() {
        for (Zombie zombie : zombies) {
            if (!zombie.isValid() || zombie.isDead()) {
                continue;
            }
            Player target = nearestPlayer(zombie.getLocation());
            if (target != null && zombie.getTarget() != target) {
                zombie.setTarget(target);
            }
        }
    }

    private void medicAura() {
        for (GamePlayer medic : players.values()) {
            if (medic.getPlayerClass() != PlayerClass.MEDIC || !medic.isAlive()) {
                continue;
            }
            Player medicPlayer = medic.getPlayer();
            if (medicPlayer == null) {
                continue;
            }
            for (GamePlayer ally : players.values()) {
                if (!ally.isAlive()) {
                    continue;
                }
                Player allyPlayer = ally.getPlayer();
                if (allyPlayer == null || allyPlayer.getWorld() != medicPlayer.getWorld()) {
                    continue;
                }
                if (allyPlayer.getLocation().distanceSquared(medicPlayer.getLocation()) > 64.0) {
                    continue;
                }
                if (allyPlayer.getHealth() < allyPlayer.getMaxHealth()) {
                    allyPlayer.setHealth(Math.min(allyPlayer.getMaxHealth(), allyPlayer.getHealth() + 2.0));
                    allyPlayer.getWorld().spawnParticle(Particle.HEART, allyPlayer.getLocation().add(0, 2, 0), 2, 0.3, 0.3, 0.3, 0);
                }
            }
        }
    }

    private void handleDowned() {
        for (GamePlayer gamePlayer : players.values()) {
            if (!gamePlayer.isDowned()) {
                continue;
            }
            Player player = gamePlayer.getPlayer();
            if (player == null) {
                continue;
            }
            long elapsed = System.currentTimeMillis() - gamePlayer.getDownedSince();
            if (gamePlayer.hasPerk(Perk.QUICK_REVIVE) && gamePlayer.getSelfRevives() > 0 && elapsed >= 5000) {
                gamePlayer.setSelfRevives(0);
                revive(gamePlayer, null, true);
                continue;
            }
            if (elapsed >= bleedoutMillis) {
                eliminate(gamePlayer, true);
                continue;
            }
            long left = Math.max(0, (bleedoutMillis - elapsed) / 1000L + 1);
            Messages.actionBar(player, "<red>Du bist am Boden! <white>" + left + "s <gray>| <yellow>Ein Teammitglied kann dich per Rechtsklick wiederbeleben");
        }
    }

    private void handleRevives() {
        List<UUID> finished = new ArrayList<>();
        for (Map.Entry<UUID, ReviveJob> entry : reviveJobs.entrySet()) {
            GamePlayer target = players.get(entry.getKey());
            ReviveJob job = entry.getValue();
            GamePlayer reviver = players.get(job.reviver());
            if (target == null || !target.isDowned() || reviver == null || !reviver.isAlive()) {
                finished.add(entry.getKey());
                continue;
            }
            Player targetPlayer = target.getPlayer();
            Player reviverPlayer = reviver.getPlayer();
            if (targetPlayer == null || reviverPlayer == null) {
                finished.add(entry.getKey());
                continue;
            }
            if (targetPlayer.getWorld() != reviverPlayer.getWorld()
                    || targetPlayer.getLocation().distanceSquared(reviverPlayer.getLocation()) > 25.0) {
                finished.add(entry.getKey());
                target.message("<red>Wiederbelebung abgebrochen <gray>(zu weit weg).");
                reviver.message("<red>Wiederbelebung abgebrochen <gray>(zu weit weg).");
                continue;
            }
            job.progress++;
            int percent = (int) Math.min(100, job.progress * 100.0 / job.required);
            target.actionBar("<green>Wiederbelebung <white>" + percent + "%");
            reviver.actionBar("<green>Du belebst <white>" + target.getName() + " <green>wieder ... <white>" + percent + "%");
            if (job.progress >= job.required) {
                finished.add(entry.getKey());
                revive(target, reviver, false);
            }
        }
        for (UUID uuid : finished) {
            reviveJobs.remove(uuid);
        }
    }

    // ------------------------------------------------------------------
    // Schaden, Niedergeschlagen, Wiederbeleben
    // ------------------------------------------------------------------

    public void downPlayer(GamePlayer gamePlayer) {
        if (state != GameState.RUNNING || gamePlayer.isDowned() || gamePlayer.isEliminated()) {
            return;
        }
        Player player = gamePlayer.getPlayer();
        if (player == null) {
            return;
        }
        gamePlayer.setDowned(true);
        gamePlayer.setDownedSince(System.currentTimeMillis());
        reviveJobs.remove(gamePlayer.getUuid());
        reviveJobs.values().removeIf(job -> job.reviver().equals(gamePlayer.getUuid()));

        player.setHealth(1.0);
        player.setInvulnerable(true);
        player.setWalkSpeed(0.05f);
        player.setFireTicks(0);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, -1, 4, false, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, -1, 4, false, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, -1, 128, false, false, false));

        broadcast("<red>" + gamePlayer.getName() + " <gray>wurde niedergeschlagen! <white>"
                + (bleedoutMillis / 1000) + "s <gray>bis zum Tod.");
        Messages.title(player, "<red><bold>NIEDERGESCHLAGEN",
                "<gray>Warte auf ein Teammitglied oder reviviere dich selbst", 0, 30, 10);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 0.6f);
        updateSidebars();

        if (aliveCount() == 0) {
            finish(false, "Alle Spieler sind niedergeschlagen worden.");
        }
    }

    public void startRevive(GamePlayer target, GamePlayer reviver) {
        if (state != GameState.RUNNING || !target.isDowned() || !reviver.isAlive()) {
            return;
        }
        if (target.getUuid().equals(reviver.getUuid())) {
            return;
        }
        ReviveJob existing = reviveJobs.get(target.getUuid());
        if (existing != null) {
            if (existing.reviver().equals(reviver.getUuid())) {
                return;
            }
            reviver.message("<red>Dieser Spieler wird bereits wiederbelebt.");
            return;
        }
        double seconds = reviveSeconds / reviver.getPlayerClass().getReviveMultiplier();
        if (reviver.hasPerk(Perk.QUICK_REVIVE)) {
            seconds /= 1.5;
        }
        int required = Math.max(1, (int) Math.ceil(seconds));
        reviveJobs.put(target.getUuid(), new ReviveJob(reviver.getUuid(), required));
        target.message("<green>" + reviver.getName() + " <gray>belebt dich wieder ...");
        reviver.message("<green>Du belebst <white>" + target.getName() + " <green>wieder ... <gray>(bleib in der Naehe)");
        Player reviverPlayer = reviver.getPlayer();
        if (reviverPlayer != null) {
            reviverPlayer.playSound(reviverPlayer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.8f);
        }
    }

    private void revive(GamePlayer target, GamePlayer reviver, boolean self) {
        target.setDowned(false);
        Player player = target.getPlayer();
        if (player != null) {
            player.setInvulnerable(false);
            player.setWalkSpeed(0.2f);
            clearEffects(player);
            refreshMaxHealth(target);
            player.setHealth(Math.max(6.0, target.maxHealth() * 0.5));
            player.setNoDamageTicks(40);
            Messages.title(player, "<green><bold>WIEDERBELEBT!", "<gray>Zurueck in den Kampf", 0, 20, 10);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
        }
        if (self) {
            broadcast("<green>" + target.getName() + " <gray>hat sich selbst wiederbelebt!");
        } else {
            broadcast("<green>" + target.getName() + " <gray>wurde von <white>"
                    + (reviver == null ? "?" : reviver.getName()) + " <gray>wiederbelebt.");
        }
        updateSidebars();
    }

    private void eliminate(GamePlayer gamePlayer, boolean bleedout) {
        if (gamePlayer.isEliminated() || state != GameState.RUNNING) {
            return;
        }
        gamePlayer.setDowned(false);
        gamePlayer.setEliminated(true);
        Player player = gamePlayer.getPlayer();
        if (player != null) {
            player.setInvulnerable(false);
            player.setWalkSpeed(0.2f);
            clearEffects(player);
            player.setGameMode(GameMode.SPECTATOR);
            player.hideBossBar(bossBar);
            Messages.title(player, "<red><bold>DU BIST TOT",
                    "<gray>Du kannst dein Team nicht mehr unterstuetzen", 0, 40, 20);
            player.playSound(player.getLocation(), Sound.ENTITY_WITHER_DEATH, 0.8f, 1f);
        }
        broadcast("<red>" + gamePlayer.getName() + " <gray>ist " + (bleedout ? "verblutet" : "gestorben") + ".");
        updateSidebars();
        if (aliveCount() == 0) {
            finish(false, "Alle Spieler sind gestorben.");
        }
    }

    public void forceEliminate(GamePlayer gamePlayer) {
        eliminate(gamePlayer, false);
    }

    public void voidRescue(GamePlayer gamePlayer) {
        Player player = gamePlayer.getPlayer();
        if (player == null) {
            return;
        }
        player.teleport(arena.getLobby());
        player.setFallDistance(0);
        if (state == GameState.RUNNING) {
            downPlayer(gamePlayer);
        }
    }

    private int aliveCount() {
        int count = 0;
        for (GamePlayer gamePlayer : players.values()) {
            if (gamePlayer.isAlive()) {
                count++;
            }
        }
        return count;
    }

    private Player nearestPlayer(Location location) {
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (GamePlayer gamePlayer : players.values()) {
            if (!gamePlayer.isAlive()) {
                continue;
            }
            Player player = gamePlayer.getPlayer();
            if (player == null || player.getWorld() != location.getWorld()) {
                continue;
            }
            double distance = player.getLocation().distanceSquared(location);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = player;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------
    // Zombie-Tod & Rundenende
    // ------------------------------------------------------------------

    public void onZombieDeath(Zombie zombie, Player killer) {
        zombies.remove(zombie);
        ZombieType type = ZombieType.read(zombie);
        if (type == ZombieType.BOMBER) {
            explode(zombie);
        }
        GamePlayer gamePlayer = killer == null ? null : players.get(killer.getUniqueId());
        if (gamePlayer != null && gamePlayer.isAlive()) {
            gamePlayer.addGold(type.getGold());
            gamePlayer.addKill();
        }
        updateSidebars();
        updateBossBar();
        checkRoundComplete();
    }

    private void explode(Zombie zombie) {
        Location location = zombie.getLocation();
        World world = location.getWorld();
        if (world == null) {
            return;
        }
        world.spawnParticle(Particle.EXPLOSION, location, 1);
        world.playSound(location, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.6f);
        for (Player player : world.getNearbyPlayers(location, 4.0)) {
            GamePlayer gamePlayer = players.get(player.getUniqueId());
            if (gamePlayer == null || !gamePlayer.isAlive()) {
                continue;
            }
            player.damage(bomberDamage);
        }
    }

    private void checkRoundComplete() {
        if (state != GameState.RUNNING || breakTicks > 0) {
            return;
        }
        if (toSpawn > 0 || !zombies.isEmpty() || spawnedThisRound == 0) {
            return;
        }
        if (round >= maxRounds) {
            finish(true, "Alle Runden ueberlebt");
            return;
        }
        int bonus = roundGold + round * roundGoldPerRound;
        for (GamePlayer gamePlayer : players.values()) {
            if (gamePlayer.isAlive()) {
                gamePlayer.addGold(bonus);
                gamePlayer.message("<gold>+ " + bonus + " Gold <gray>fuer das Ueberleben der Runde.");
            }
        }
        breakTicks = roundBreakSeconds;
        broadcast("<green>Runde " + round + " geschafft! <gray>Naechste Runde in <white>"
                + breakTicks + "s<gray>. Jetzt einkaufen!");
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getPlayer();
            if (player != null) {
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
            }
        }
        updateSidebars();
        updateBossBar();
    }

    // ------------------------------------------------------------------
    // Shop & Klassen
    // ------------------------------------------------------------------

    public void openShop(Player player) {
        GamePlayer gamePlayer = players.get(player.getUniqueId());
        if (gamePlayer == null) {
            return;
        }
        if (state != GameState.RUNNING) {
            Messages.send(player, "Der Shop ist erst waehrend einer Partie verfuegbar.");
            return;
        }
        if (gamePlayer.isDowned() || gamePlayer.isEliminated()) {
            Messages.send(player, "Du kannst den Shop gerade nicht benutzen.");
            return;
        }
        new ShopMenu(plugin, this, gamePlayer).open(player);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.4f);
    }

    public void openClasses(Player player) {
        GamePlayer gamePlayer = players.get(player.getUniqueId());
        if (gamePlayer == null) {
            return;
        }
        if (state != GameState.WAITING) {
            Messages.send(player, "Die Klasse kann nur in der Lobby gewaehlt werden.");
            return;
        }
        new ClassMenu(plugin, this, gamePlayer).open(player);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.4f);
    }

    public boolean buyWeapon(GamePlayer gamePlayer, Weapon weapon) {
        if (state != GameState.RUNNING || gamePlayer.isDowned() || gamePlayer.isEliminated()) {
            return false;
        }
        if (gamePlayer.getWeapon() == weapon) {
            return false;
        }
        if (!gamePlayer.spend(weapon.getCost())) {
            gamePlayer.message("<red>Du hast nicht genug Gold <gray>(<gold>" + weapon.getCost() + " Gold<gray> benoetigt).");
            Player player = gamePlayer.getPlayer();
            if (player != null) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            }
            return false;
        }
        equipWeapon(gamePlayer, weapon);
        gamePlayer.message("<green>Du hast <white>" + weapon.getDisplay() + " <green>gekauft!");
        return true;
    }

    public void equipWeapon(GamePlayer gamePlayer, Weapon weapon) {
        gamePlayer.setWeapon(weapon);
        Player player = gamePlayer.getPlayer();
        if (player != null) {
            player.getInventory().setItem(0, weapon.createItem());
            player.getInventory().setHeldItemSlot(0);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.7f);
            player.updateInventory();
        }
    }

    public boolean buyPerk(GamePlayer gamePlayer, Perk perk) {
        if (state != GameState.RUNNING || gamePlayer.isDowned() || gamePlayer.isEliminated()) {
            return false;
        }
        if (gamePlayer.hasPerk(perk)) {
            return false;
        }
        if (!gamePlayer.spend(perk.getCost())) {
            gamePlayer.message("<red>Du hast nicht genug Gold <gray>(<gold>" + perk.getCost() + " Gold<gray> benoetigt).");
            Player player = gamePlayer.getPlayer();
            if (player != null) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            }
            return false;
        }
        gamePlayer.getPerks().add(perk);
        applyPerk(gamePlayer, perk);
        gamePlayer.message("<light_purple>" + perk.getDisplay() + " <green>gekauft! <gray>(" + perk.getShortEffect() + ")");
        return true;
    }

    private void applyPerk(GamePlayer gamePlayer, Perk perk) {
        Player player = gamePlayer.getPlayer();
        if (player == null) {
            return;
        }
        switch (perk) {
            case JUGGERNOG -> {
                refreshMaxHealth(gamePlayer);
                AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null) {
                    player.setHealth(Math.min(maxHealth.getValue(), player.getHealth() + 8.0));
                }
            }
            case SPEED_COLA -> {
                // wird beim Schiessen beruecksichtigt
            }
            case QUICK_REVIVE -> gamePlayer.setSelfRevives(1);
            case STAMIN_UP -> applySpeed(gamePlayer);
        }
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.3f);
    }

    private void applySpeed(GamePlayer gamePlayer) {
        Player player = gamePlayer.getPlayer();
        if (player != null) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, -1, 0, false, false, false));
        }
    }

    public void refreshMaxHealth(GamePlayer gamePlayer) {
        Player player = gamePlayer.getPlayer();
        if (player == null) {
            return;
        }
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        double value = 20.0 + gamePlayer.getPlayerClass().getBonusHealth() * 2.0
                + (gamePlayer.hasPerk(Perk.JUGGERNOG) ? 8.0 : 0.0);
        maxHealth.setBaseValue(Math.max(6.0, value));
        if (player.getHealth() > maxHealth.getValue()) {
            player.setHealth(maxHealth.getValue());
        }
    }

    public void fireWeapon(Player player, GamePlayer gamePlayer, Weapon weapon) {
        if (state != GameState.RUNNING || gamePlayer.isDowned() || gamePlayer.isEliminated()) {
            return;
        }
        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (player.getCooldown(inHand.getType()) > 0) {
            return;
        }
        double factor = gamePlayer.hasPerk(Perk.SPEED_COLA) ? 0.65 : 1.0;
        int cooldown = Math.max(1, (int) Math.round(weapon.getCooldownTicks() * factor));
        player.setCooldown(inHand.getType(), cooldown);
        Guns.fire(this, player, gamePlayer, weapon);
        if (weapon == Weapon.SHOTGUN || weapon == Weapon.SNIPER || weapon == Weapon.RAILGUN) {
            player.setVelocity(player.getVelocity().add(player.getEyeLocation().getDirection().normalize().multiply(-0.18)));
        }
    }

    // ------------------------------------------------------------------
    // Anzeige
    // ------------------------------------------------------------------

    private void updateSidebars() {
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getPlayer();
            if (player == null) {
                continue;
            }
            if (gamePlayer.getSidebar() == null) {
                gamePlayer.setSidebar(new Sidebar(player, Messages.parse("<gold><bold>ZOMBIES")));
            }
            gamePlayer.getSidebar().setLines(buildLines(gamePlayer));
        }
    }

    private List<Component> buildLines(GamePlayer gamePlayer) {
        List<Component> lines = new ArrayList<>();
        lines.add(Messages.parse("<gray>" + arena.getDisplayName()));
        lines.add(Component.empty());
        if (state == GameState.WAITING) {
            lines.add(Messages.parse("<white>Spieler: <green>" + players.size() + "<gray>/<green>" + arena.getMaxPlayers()));
            if (countdown > 0) {
                lines.add(Messages.parse("<white>Start in: <yellow>" + countdown + "s"));
            } else {
                lines.add(Messages.parse("<white>Status: <yellow>Warten auf Spieler"));
            }
            lines.add(Component.empty());
            lines.add(Messages.parse("<white>Klasse: <aqua>" + gamePlayer.getPlayerClass().getDisplay()));
            lines.add(Component.empty());
            lines.add(Messages.parse("<gray>Kompass: Klasse waehlen"));
        } else if (state == GameState.RUNNING) {
            int remaining = zombies.size() + Math.max(0, toSpawn);
            lines.add(Messages.parse("<white>Runde: <green>" + round + "<gray>/<green>" + maxRounds));
            lines.add(Messages.parse("<white>Zombies: <red>" + remaining));
            lines.add(Component.empty());
            lines.add(Messages.parse("<white>Gold: <gold>" + gamePlayer.getGold()));
            lines.add(Messages.parse("<white>Kills: <yellow>" + gamePlayer.getKills()));
            lines.add(Component.empty());
            lines.add(Messages.parse("<white>Klasse: <aqua>" + gamePlayer.getPlayerClass().getDisplay()));
            lines.add(Messages.parse("<white>Perks: <light_purple>" + gamePlayer.getPerks().size() + "<gray>/<light_purple>4"));
            lines.add(Component.empty());
            lines.add(Messages.parse("<white>Team:"));
            int shown = 0;
            for (GamePlayer member : players.values()) {
                if (shown >= 4) {
                    break;
                }
                String status;
                if (member.isEliminated()) {
                    status = "<dark_gray>● ";
                } else if (member.isDowned()) {
                    status = "<red>● ";
                } else {
                    status = "<green>● ";
                }
                lines.add(Messages.parse(status + "<white>" + member.getName()));
                shown++;
            }
        } else {
            lines.add(Messages.parse("<white>Status: <red>Spiel beendet"));
        }
        return lines;
    }

    private void updateBossBar() {
        if (state == GameState.WAITING) {
            if (countdown > 0) {
                bossBar.name(Messages.parse("<gold>Start in <white>" + countdown + "s"));
                bossBar.progress(Math.max(0f, Math.min(1f, countdown / (float) Math.max(1, countdownSeconds))));
            } else {
                bossBar.name(Messages.parse("<red>Warte auf Spieler ..."));
                bossBar.progress(1.0f);
            }
            return;
        }
        if (breakTicks > 0) {
            bossBar.name(Messages.parse("<green>Runde " + round + " geschafft! <gray>Weiter in <white>" + breakTicks + "s"));
            bossBar.progress(1.0f);
            return;
        }
        int remaining = zombies.size() + Math.max(0, toSpawn);
        float progress = totalThisRound <= 0 ? 0f : Math.min(1f, Math.max(0f, remaining / (float) totalThisRound));
        bossBar.name(Messages.parse("<red><bold>Runde " + round + " <dark_gray>| <white>" + remaining + " Zombies"));
        bossBar.progress(progress);
    }

    public void updateLobbyItem(Player player) {
        GamePlayer gamePlayer = players.get(player.getUniqueId());
        if (gamePlayer == null || state != GameState.WAITING) {
            return;
        }
        player.getInventory().setItem(0, Items.menuItem("class", Material.COMPASS,
                "<aqua>Klasse: <white>" + gamePlayer.getPlayerClass().getDisplay(),
                List.of("<gray>Rechtsklick zum Aendern")));
        player.updateInventory();
        updateSidebars();
    }

    public void updateZombieName(Zombie zombie) {
        if (zombie.isValid() && !zombie.isDead()) {
            zombie.customName(ZombieType.read(zombie).nameFor(zombie));
        }
    }

    // ------------------------------------------------------------------
    // Ende
    // ------------------------------------------------------------------

    private void finish(boolean victory, String reason) {
        if (state == GameState.ENDING || state == GameState.WAITING || closed) {
            return;
        }
        state = GameState.ENDING;
        if (spawnTask != null) {
            spawnTask.cancel();
            spawnTask = null;
        }
        clearZombies();
        bossBar.progress(1.0f);
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getPlayer();
            if (player == null) {
                continue;
            }
            if (victory) {
                Messages.title(player, "<gold><bold>SIEG!", "<gray>Alle Runden ueberlebt", 5, 60, 20);
                player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            } else {
                Messages.title(player, "<red><bold>GAME OVER", "<gray>" + reason, 5, 60, 20);
                player.playSound(player.getLocation(), Sound.ENTITY_WITHER_DEATH, 1f, 0.7f);
            }
        }
        broadcast(victory
                ? "<gold><bold>SIEG! <gray>Ihr habt alle " + maxRounds + " Runden ueberlebt."
                : "<red><bold>Game Over! <gray>" + reason);
        Bukkit.getScheduler().runTaskLater(plugin, this::cleanup, 120L);
    }

    private void cleanup() {
        if (closed) {
            return;
        }
        closed = true;
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        if (spawnTask != null) {
            spawnTask.cancel();
            spawnTask = null;
        }
        clearZombies();
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.hideBossBar(bossBar);
        }
        for (GamePlayer gamePlayer : players.values()) {
            Player player = gamePlayer.getPlayer();
            if (player != null) {
                gamePlayer.getSnapshot().restore(player);
            }
        }
        players.clear();
        reviveJobs.clear();
        plugin.getGameManager().unregister(this);
    }

    /**
     * Sofortiges Aufraeumen ohne Ansagen (Server-Stop / Reload).
     */
    public void forceClose() {
        cleanup();
    }

    private void clearZombies() {
        for (Zombie zombie : new ArrayList<>(zombies)) {
            if (zombie.isValid()) {
                zombie.remove();
            }
        }
        zombies.clear();
        for (World world : Bukkit.getWorlds()) {
            for (Zombie zombie : world.getEntitiesByClass(Zombie.class)) {
                if (isZombie(zombie)) {
                    zombie.remove();
                }
            }
        }
    }

    private void broadcast(String text) {
        for (GamePlayer gamePlayer : players.values()) {
            gamePlayer.message(text);
        }
    }

    private static void clearEffects(Player player) {
        for (PotionEffect effect : new ArrayList<>(player.getActivePotionEffects())) {
            player.removePotionEffect(effect.getType());
        }
    }

    private static final class ReviveJob {
        private final UUID reviver;
        private final int required;
        private int progress;

        private ReviveJob(UUID reviver, int required) {
            this.reviver = reviver;
            this.required = required;
        }

        public UUID reviver() {
            return reviver;
        }

        public int required() {
            return required;
        }
    }
}
