package de.pebbles.teleport;

import de.pebbles.teleport.commands.TpaCommand;
import de.pebbles.teleport.commands.RtpCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class PebblesTelepotPlugin extends JavaPlugin {

    private TpaManager tpaManager;

    @Override
    public void onEnable() {
        tpaManager = new TpaManager(this);

        TpaCommand tpaCommand = new TpaCommand(this, tpaManager);
        RtpCommand rtpCommand = new RtpCommand(this);

        getCommand("tpa").setExecutor(tpaCommand);
        getCommand("tpa").setTabCompleter(tpaCommand);

        getCommand("wild").setExecutor(rtpCommand);

        getLogger().info("Pebbles-Teleport wurde aktiviert!");
    }

    @Override
    public void onDisable() {
        tpaManager.cancelAll();
        getLogger().info("Pebbles-Teleport wurde deaktiviert!");
    }

    public TpaManager getTpaManager() {
        return tpaManager;
    }
}
