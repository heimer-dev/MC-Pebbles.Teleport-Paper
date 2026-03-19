package de.pebbles.teleport;

import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Verwaltet offene TPA-Anfragen und deren Ablauf-Timer.
 * Schlüssel: UUID des Zielspielers (der die Anfrage erhält)
 * Wert:       TpaRequest mit Absender und Timer-Task
 */
public class TpaManager {

    private static final int REQUEST_TIMEOUT_SECONDS = 60;

    private final PebblesTelepotPlugin plugin;
    // target UUID -> request
    private final Map<UUID, TpaRequest> pendingRequests = new HashMap<>();

    public TpaManager(PebblesTelepotPlugin plugin) {
        this.plugin = plugin;
    }

    /** Erstellt eine neue TPA-Anfrage. Überschreibt eine vorherige Anfrage desselben Senders. */
    public void createRequest(Player sender, Player target) {
        // Vorherige Anfrage desselben Senders an denselben Ziel aufräumen
        pendingRequests.values().removeIf(r -> {
            if (r.getSenderUuid().equals(sender.getUniqueId())) {
                r.getTask().cancel();
                return true;
            }
            return false;
        });

        BukkitTask task = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            TpaRequest req = pendingRequests.remove(target.getUniqueId());
            if (req != null) {
                Player s = plugin.getServer().getPlayer(req.getSenderUuid());
                Player t = plugin.getServer().getPlayer(target.getUniqueId());
                if (s != null) s.sendMessage(Chat.prefix("§eDeine TPA-Anfrage an §f" + target.getName() + " §eist abgelaufen."));
                if (t != null) t.sendMessage(Chat.prefix("§eDie TPA-Anfrage von §f" + (s != null ? s.getName() : "Jemand") + " §eist abgelaufen."));
            }
        }, REQUEST_TIMEOUT_SECONDS * 20L);

        pendingRequests.put(target.getUniqueId(), new TpaRequest(sender.getUniqueId(), sender.getName(), task));
    }

    /** Gibt true zurück, wenn ein offener Request für diesen Ziel-Spieler existiert. */
    public boolean hasRequest(Player target) {
        return pendingRequests.containsKey(target.getUniqueId());
    }

    /** Holt die offene Anfrage für diesen Ziel-Spieler (kann null sein). */
    public TpaRequest getRequest(Player target) {
        return pendingRequests.get(target.getUniqueId());
    }

    /** Entfernt und gibt die Anfrage zurück. Bricht den Timer ab. */
    public TpaRequest acceptRequest(Player target) {
        TpaRequest req = pendingRequests.remove(target.getUniqueId());
        if (req != null) req.getTask().cancel();
        return req;
    }

    /** Entfernt und gibt die Anfrage zurück. Bricht den Timer ab. */
    public TpaRequest denyRequest(Player target) {
        return acceptRequest(target); // gleiche Logik, nur Nachrichten unterschiedlich
    }

    /** Bricht alle laufenden Tasks ab (beim Plugin-Deaktivieren). */
    public void cancelAll() {
        pendingRequests.values().forEach(r -> r.getTask().cancel());
        pendingRequests.clear();
    }
}
