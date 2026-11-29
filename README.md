# Zombies

Ein Hypixel-Zombies-Minispiel als Paper-Plugin: rundenbasierte Zombie-Wellen, vier Klassen,
Gold-Shop mit Waffen und Perks, Niedergeschlagen-/Wiederbeleben-System, Bosse und Sidebar.

## Voraussetzungen

- Paper **1.21.10** oder neuer (API-Version `1.21`, kompiliert gegen `paper-api 1.21.10`)
- Java 21
- Maven (nur zum Bauen)

## Bauen

```bash
mvn package
```

Die fertige Datei liegt danach unter `target/Zombies-1.0.0.jar` und kommt in den
`plugins`-Ordner des Servers.

## Arena einrichten

Nach dem ersten Start liegt `plugins/Zombies/arenas.yml` bereit. Eine Arena wird direkt
im Spiel eingerichtet (du brauchst `zombies.admin`, also OP):

```
/zombies arena create stadt
/zombies arena lobby stadt            # Lobby an deiner Position
/zombies arena addplayerspawn stadt   # Spieler-Startpunkt (mehrere möglich)
/zombies arena addzombiespawn stadt   # Zombie-Spawnpunkt (mehrere empfohlen)
/zombies arena info stadt             # prüfen, ob alles gesetzt ist
```

Danach `arenas.yml` nicht mehr von Hand bearbeiten, die Befehle speichern automatisch.

## Befehle

| Befehl | Zweck |
| --- | --- |
| `/zombies join [arena]` | Partie beitreten |
| `/zombies leave` | Partie verlassen |
| `/zombies start [arena]` | Partie sofort starten (Admin) |
| `/zombies arena create/delete/list/lobby/addplayerspawn/addzombiespawn/tp/info` | Arena-Verwaltung (Admin) |
| `/zombies reload` | Config und Arenen neu laden (Admin) |

Im Spiel: **Kompass** = Klasse wählen (Lobby), **Netherstern** = Shop, **Rotes Bett** = verlassen.

## Spielablauf

- Ab der eingestellten Mindestspielerzahl läuft ein Countdown, dann beginnt Runde 1.
- Jede Runde spawnt mehr und stärkere Zombies; alle 5 Runden erscheint ein Boss.
- Zombie-Kills geben Gold. Im Shop kaufst du stärkere Waffen und Perks
  (Juggernog, Speed Cola, Quick Revive, Stamin-Up).
- Erreichst du 0 Herzen, bist du **niedergeschlagen**: Ein Teammitglied belebt dich per
  Rechtsklick wieder (Dauer je nach Klasse/Perk), sonst verblutest du.
  Mit Quick Revive kannst du dich einmal selbst wiederbeleben.
- Sind alle Spieler unten, ist die Partie verloren. Wer alle Runden übersteht, gewinnt.

## Klassen

| Klasse | Startwaffe | Besonderheit |
| --- | --- | --- |
| Soldat | Sturmgewehr | +10 % Waffenschaden |
| Tank | Schrotflinte | +6 Herzen, -10 % Waffenschaden |
| Medic | Pistole | heilt Verbündete, 2x schnellere Wiederbelebung |
| Sniper | Scharfschütze | +15 % Waffenschaden, -2 Herzen |

## Konfiguration

`plugins/Zombies/config.yml` steuert unter `settings` unter anderem:

- `max-rounds`, `countdown-seconds`, `start-gold`
- Zombie-Anzahl (`zombie-base`, `zombie-per-round`, `zombie-per-player`) und `spawn-interval-ticks`
- Lebenspunkte-Skalierung (`base-health`, `health-per-round`)
- `bleedout-seconds`, `revive-seconds`, `boss-every-rounds`

Texte im Plugin nutzen [MiniMessage](https://docs.advntr.dev/minimessage/format.html)
(`<red>`, `<gray>`, ...).

## Hinweis zur Version

Minecraft-Versionen `1.22`/`1.23` existieren nicht; das Plugin zielt auf Paper
**1.21.10+** und nutzt ausschließlich stabile Bukkit-/Paper-APIs.
