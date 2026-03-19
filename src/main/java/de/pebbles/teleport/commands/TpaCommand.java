package de.pebbles.teleport.commands;

import de.pebbles.teleport.Chat;
import de.pebbles.teleport.PebblesTelepotPlugin;
import de.pebbles.teleport.TpaManager;
import de.pebbles.teleport.TpaRequest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Behandelt die Befehle:
 *   /tpa <Spieler>    – Anfrage senden          (Alias: /plitsch)
 *   /tpaccept          – Anfrage annehmen
 *   /tpadeny           – Anfrage ablehnen
 *
 * Alle drei sind im plugin.yml unter dem Befehl "tpa" mit Aliasen registriert.
 */
public class TpaCommand implements CommandExecutor, TabCompleter {

    private final PebblesTelepotPlugin plugin;
    private final TpaManager tpaManager;

    public TpaCommand(PebblesTelepotPlugin plugin, TpaManager tpaManager) {
        this.plugin = plugin;
        this.tpaManager = tpaManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Chat.prefix("§cNur Spieler können diesen Befehl nutzen."));
            return true;
        }

        String lowerLabel = label.toLowerCase();

        // /tpaccept
        if (lowerLabel.equals("tpaccept")) {
            handleAccept(player);
            return true;
        }

        // /tpadeny
        if (lowerLabel.equals("tpadeny")) {
            handleDeny(player);
            return true;
        }

        // /tpa oder /plitsch – Anfrage senden
        if (args.length == 0) {
            player.sendMessage(Chat.prefix("§cVerwendung: /" + label + " <Spieler>"));
            return true;
        }

        // Sonderfall: Spieler schreibt "/tpa accept" oder "/tpa deny"
        if (args[0].equalsIgnoreCase("accept")) {
            handleAccept(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("deny") || args[0].equalsIgnoreCase("ablehnen")) {
            handleDeny(player);
            return true;
        }

        // Ziel-Spieler suchen
        Player target = plugin.getServer().getPlayer(args[0]);
        if (target == null) {
            player.sendMessage(Chat.prefix("§cSpieler §f" + args[0] + " §cist nicht online."));
            return true;
        }
        if (target.equals(player)) {
            player.sendMessage(Chat.prefix("§cDu kannst dir selbst keine TPA-Anfrage senden."));
            return true;
        }

        tpaManager.createRequest(player, target);

        player.sendMessage(Chat.prefix("§aTPA-Anfrage an §f" + target.getName() + " §agesendet. Sie läuft in §f60 Sekunden §aab."));
        target.sendMessage(Chat.prefix("§f" + player.getName() + " §amöchte zu dir teleportiert werden."));
        target.sendMessage(Chat.prefix("§a  /tpaccept §7– Annehmen   §c/tpadeny §7– Ablehnen"));
        return true;
    }

    private void handleAccept(Player target) {
        if (!tpaManager.hasRequest(target)) {
            target.sendMessage(Chat.prefix("§cDu hast keine offene TPA-Anfrage."));
            return;
        }

        TpaRequest req = tpaManager.acceptRequest(target);
        Player sender = plugin.getServer().getPlayer(req.getSenderUuid());

        if (sender == null) {
            target.sendMessage(Chat.prefix("§cDer Spieler ist inzwischen offline."));
            return;
        }

        sender.teleport(target.getLocation());
        sender.sendMessage(Chat.prefix("§aDeine TPA-Anfrage wurde angenommen. Du wirst zu §f" + target.getName() + " §ateleportiert."));
        target.sendMessage(Chat.prefix("§aDu hast die TPA-Anfrage von §f" + sender.getName() + " §aangenommen."));
    }

    private void handleDeny(Player target) {
        if (!tpaManager.hasRequest(target)) {
            target.sendMessage(Chat.prefix("§cDu hast keine offene TPA-Anfrage."));
            return;
        }

        TpaRequest req = tpaManager.denyRequest(target);
        Player sender = plugin.getServer().getPlayer(req.getSenderUuid());

        target.sendMessage(Chat.prefix("§cDu hast die TPA-Anfrage von §f" + req.getSenderName() + " §cabgelehnt."));
        if (sender != null) {
            sender.sendMessage(Chat.prefix("§c" + target.getName() + " hat deine TPA-Anfrage abgelehnt."));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return List.of();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            return plugin.getServer().getOnlinePlayers().stream()
                    .filter(p -> !p.equals(player))
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(prefix))
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
