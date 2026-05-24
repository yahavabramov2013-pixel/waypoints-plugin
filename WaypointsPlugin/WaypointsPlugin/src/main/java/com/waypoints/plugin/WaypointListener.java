package com.waypoints.plugin;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.entity.Player;

public class WaypointListener implements Listener {

    private final WaypointsPlugin plugin;
    private final WaypointManager manager;

    public WaypointListener(WaypointsPlugin plugin, WaypointManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        manager.onPlayerJoin(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        manager.onPlayerQuit(event.getPlayer());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!manager.isDeathWaypointEnabled(player.getUniqueId())) return;
        Waypoint deathWp = new Waypoint("\u00a7cDeath", player.getLocation());
        manager.addWaypoint(player.getUniqueId(), deathWp);
        player.sendMessage("\u00a7c\u2620 Death waypoint set at your location!");
    }
}
