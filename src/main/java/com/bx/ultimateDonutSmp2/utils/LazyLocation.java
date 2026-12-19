package com.bx.ultimateDonutSmp2.utils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public class LazyLocation extends Location {

    private final String worldName;
    // The network server this location belongs to, for homes, warps and team homes saved in
    // cross-server mode. Null means this server, as it always did.
    private final String serverId;

    public LazyLocation(String worldName, double x, double y, double z, float yaw, float pitch) {
        this(null, worldName, x, y, z, yaw, pitch);
    }

    public LazyLocation(String serverId, String worldName, double x, double y, double z, float yaw, float pitch) {
        super(Bukkit.getWorld(worldName), x, y, z, yaw, pitch);
        this.worldName = worldName;
        this.serverId = serverId == null || serverId.isBlank() ? null : serverId;
    }

    @Override
    public World getWorld() {
        World w = super.getWorld();
        if (w == null && worldName != null) {
            w = Bukkit.getWorld(worldName);
            if (w != null) {
                setWorld(w);
            }
        }
        return w;
    }

    public String getWorldName() {
        return worldName;
    }

    public String getServerId() {
        return serverId;
    }

    /** The server a location was saved on, or null for a plain location or one with no server. */
    public static String serverIdOf(Location location) {
        return location instanceof LazyLocation lazy ? lazy.getServerId() : null;
    }

    @Override
    public LazyLocation clone() {
        return (LazyLocation) super.clone();
    }
}
