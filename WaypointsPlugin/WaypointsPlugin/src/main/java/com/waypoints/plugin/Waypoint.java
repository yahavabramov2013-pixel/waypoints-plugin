package com.waypoints.plugin;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public class Waypoint {
    private String name;
    private String worldName;
    private double x, y, z;

    public Waypoint(String name, Location location) {
        this.name = name;
        this.worldName = location.getWorld().getName();
        this.x = location.getX();
        this.y = location.getY();
        this.z = location.getZ();
    }

    public Waypoint(String name, String worldName, double x, double y, double z) {
        this.name = name;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public String getName() { return name; }
    public String getWorldName() { return worldName; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }

    public Location getLocation() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;
        return new Location(world, x, y, z);
    }

    public String toConfigString() {
        return worldName + "," + x + "," + y + "," + z;
    }

    public static Waypoint fromConfigString(String name, String data) {
        String[] parts = data.split(",");
        return new Waypoint(name, parts[0],
                Double.parseDouble(parts[1]),
                Double.parseDouble(parts[2]),
                Double.parseDouble(parts[3]));
    }
}
