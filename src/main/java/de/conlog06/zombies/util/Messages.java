package de.conlog06.zombies.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;

/**
 * Zentrale Text-Ausgabe. Alle Texte werden mit MiniMessage geparst.
 */
public final class Messages {

    public static final String PREFIX = "<dark_gray>[<red>Zombies<dark_gray>] <gray>";

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private Messages() {
    }

    public static Component parse(String text) {
        return MINI.deserialize(text);
    }

    public static void send(CommandSender sender, String text) {
        sender.sendMessage(parse(PREFIX + text));
    }

    public static void raw(CommandSender sender, String text) {
        sender.sendMessage(parse(text));
    }

    public static void actionBar(Player player, String text) {
        player.sendActionBar(parse(text));
    }

    public static void title(Player player, String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        Title.Times times = Title.Times.times(
                Duration.ofMillis(fadeInTicks * 50L),
                Duration.ofMillis(stayTicks * 50L),
                Duration.ofMillis(fadeOutTicks * 50L));
        player.showTitle(Title.title(parse(title), parse(subtitle), times));
    }
}
