package de.conlog06.zombies.combat;

import de.conlog06.zombies.game.GameInstance;
import de.conlog06.zombies.game.GamePlayer;
import de.conlog06.zombies.player.Weapon;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Trefferberechnung der Schusswaffen. Es wird ein Strahl bis zum ersten
 * Zombie oder Block gezogen, damit man nicht durch Waende schiesst.
 */
public final class Guns {

    private Guns() {
    }

    public static void fire(GameInstance game, Player player, GamePlayer gamePlayer, Weapon weapon) {
        World world = player.getWorld();
        Location eye = player.getEyeLocation();
        Vector baseDirection = eye.getDirection().normalize();
        double damage = weapon.getDamage() * gamePlayer.getPlayerClass().getDamageMultiplier();
        Random random = ThreadLocalRandom.current();

        for (int pellet = 0; pellet < Math.max(1, weapon.getPellets()); pellet++) {
            Vector direction = baseDirection.clone();
            double spread = weapon.getSpread();
            if (spread > 0) {
                direction.add(new Vector(
                        (random.nextDouble() - 0.5) * spread,
                        (random.nextDouble() - 0.5) * spread,
                        (random.nextDouble() - 0.5) * spread)).normalize();
            }
            trace(world, player, game, weapon, eye, direction, damage);
        }

        world.playSound(eye, weapon.getSound(), 1.0f, weapon.getSoundPitch());
    }

    private static void trace(World world, Player shooter, GameInstance game, Weapon weapon,
                              Location eye, Vector direction, double damage) {
        double maxDistance = weapon.getRange();
        RayTraceResult blockHit = world.rayTraceBlocks(eye, direction, maxDistance);
        if (blockHit != null && blockHit.getHitPosition() != null) {
            maxDistance = Math.min(maxDistance, blockHit.getHitPosition().distance(eye.toVector()));
        }

        RayTraceResult entityHit = world.rayTraceEntities(eye, direction, maxDistance, 0.6,
                entity -> entity instanceof Zombie && !entity.isDead() && game.isZombie(entity));

        for (double distance = 0.8; distance < maxDistance; distance += 0.8) {
            Location point = eye.clone().add(direction.clone().multiply(distance));
            world.spawnParticle(Particle.SMOKE, point, 1, 0, 0, 0, 0);
        }

        if (entityHit != null && entityHit.getHitEntity() instanceof Zombie zombie) {
            zombie.damage(damage, shooter);
            Vector knockback = direction.clone().multiply(weapon.getKnockback());
            zombie.setVelocity(zombie.getVelocity().add(knockback));
            Location hit = zombie.getLocation().add(0, 1, 0);
            world.spawnParticle(Particle.CRIT, hit, 10, 0.25, 0.35, 0.25, 0.1);
            world.playSound(hit, Sound.ENTITY_PLAYER_ATTACK_CRIT, 0.9f, 1.4f);
        } else if (blockHit != null && blockHit.getHitPosition() != null) {
            Location hit = blockHit.getHitPosition().toLocation(world);
            world.spawnParticle(Particle.CRIT, hit, 4, 0.1, 0.1, 0.1, 0.02);
        }
    }
}
