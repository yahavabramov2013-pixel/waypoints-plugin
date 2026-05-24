package com.waypoints.plugin;

import org.bukkit.plugin.java.JavaPlugin;

public class WaypointsPlugin extends JavaPlugin {

    private WaypointManager manager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        manager = new WaypointManager(this);
        getServer().getPluginManager().registerEvents(new WaypointListener(this, manager), this);
        getCommand("wp").setExecutor(new WaypointCommand(this, manager));
        getLogger().info("WaypointsPlugin enabled!");
    }

    @Override
    public void onDisable() {
        if (manager != null) manager.cleanup();
        getLogger().info("WaypointsPlugin disabled.");
    }

    public WaypointManager getManager() { return manager; }
}
