package de.pebbles.teleport.commands;

import de.pebbles.teleport.Chat;
import de.pebbles.teleport.PebblesTelepotPlugin;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Random;

/**
 * Behandelt die Befehle:
 *   /wild    – Zufallsteleport   (Aliases: /rtp, /platsch)
 *
 * Sucht einen sicheren, zufälligen Standort in der aktuellen Welt des Spielers.
 * Nether/End werden auf eine kleinere Radius-Grenze begrenzt.
 */
public class RtpCommand implements CommandExecutor {

    // Maximaler Radius für die Suche (in Blöcken von 0,0)
    private static final int OVERWORLD_MAX = 10_000;
    private static final int OTHER_MAX = 3_000;
    // Maximale Suchversuche, bevor aufgegeben wird
    private static final int MAX_ATTEMPTS = 25;

    private final PebblesTelepotPlugin plugin;
    private final Random random = new Random();

    public RtpCommand(PebblesTelepotPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Chat.prefix("§cNur Spieler können diesen Befehl nutzen."));
            return true;
        }

        player.sendMessage(Chat.prefix("§eSuche einen sicheren Ort..."));

        // Asynchrone Suche, um den Hauptthread nicht zu blockieren
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            World world = player.getWorld();
            int maxRadius = getMaxRadius(world);
            Location safe = findSafeLocation(world, maxRadius);

            if (safe == null) {
                plugin.getServer().getScheduler().runTask(plugin, () ->
                        player.sendMessage(Chat.prefix("§cKonnte keinen sicheren Ort finden. Versuche es erneut.")));
                return;
            }

            // Teleport muss im Hauptthread stattfinden
            Location finalSafe = safe;
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                player.teleport(finalSafe);
                player.sendMessage(Chat.prefix("§aDu wurdest zu §fX:" + finalSafe.getBlockX()
                        + " Z:" + finalSafe.getBlockZ() + " §ateleportiert!"));
            });
        });

        return true;
    }

    private int getMaxRadius(World world) {
        return switch (world.getEnvironment()) {
            case NORMAL -> OVERWORLD_MAX;
            default -> OTHER_MAX;
        };
    }

    /**
     * Sucht einen zufälligen, sicheren Standort (kein Lava, Wasser, Leere).
     * Gibt null zurück, wenn nach MAX_ATTEMPTS kein Ort gefunden wurde.
     */
    private Location findSafeLocation(World world, int maxRadius) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            int x = random.nextInt(maxRadius * 2) - maxRadius;
            int z = random.nextInt(maxRadius * 2) - maxRadius;

            // Chunk laden und höchsten Block ermitteln
            // getHighestBlockYAt lädt den Chunk synchron – wir sind bereits async
            int y = world.getHighestBlockYAt(x, z);
            if (y <= world.getMinHeight()) continue;

            Location candidate = new Location(world, x + 0.5, y + 1, z + 0.5);
            candidate.setYaw(0);
            candidate.setPitch(0);

            if (isSafe(world, x, y, z)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Prüft, ob der Standort für einen Spieler sicher ist:
     * - Fußblock: fest & kein Lava/Wasser
     * - Kopfblock & Körperblock: Luft oder passierbar
     */
    private boolean isSafe(World world, int x, int y, int z) {
        Block feet = world.getBlockAt(x, y, z);
        Block body = world.getBlockAt(x, y + 1, z);
        Block head = world.getBlockAt(x, y + 2, z);

        // Fußblock muss begehbar sein (kein Wasser, keine Lava, kein Feuer)
        if (feet.isPassable()) return false;
        Material footType = feet.getType();
        if (footType == Material.LAVA || footType == Material.WATER
                || footType == Material.FIRE || footType == Material.SOUL_FIRE) return false;

        // Körper und Kopf müssen frei sein
        if (!body.isPassable() || !head.isPassable()) return false;

        // Kein Wasser an Körper- oder Kopf-Position
        if (body.getType() == Material.WATER || head.getType() == Material.WATER) return false;

        return true;
    }
}
