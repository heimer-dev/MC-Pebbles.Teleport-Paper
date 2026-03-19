package de.pebbles.teleport;

import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;

public class TpaRequest {

    private final UUID senderUuid;
    private final String senderName;
    private final BukkitTask task;

    public TpaRequest(UUID senderUuid, String senderName, BukkitTask task) {
        this.senderUuid = senderUuid;
        this.senderName = senderName;
        this.task = task;
    }

    public UUID getSenderUuid() {
        return senderUuid;
    }

    public String getSenderName() {
        return senderName;
    }

    public BukkitTask getTask() {
        return task;
    }
}
