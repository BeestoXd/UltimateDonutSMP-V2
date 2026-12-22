package com.bx.ultimateDonutSmp2.utils;

import java.util.UUID;

/**
 * Where a player on another server was standing. The server that finishes the teleport uses the
 * player's current position when they are still there, and these coordinates when they are not.
 */
public class PlayerLocation extends LazyLocation {

    private final UUID player;

    public PlayerLocation(UUID player, String serverId, String worldName,
                          double x, double y, double z, float yaw, float pitch) {
        super(serverId, worldName, x, y, z, yaw, pitch);
        this.player = player;
    }

    public UUID getPlayer() {
        return player;
    }
}
