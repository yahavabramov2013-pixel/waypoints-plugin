package com.waypoints.plugin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public class WaypointCommand implements CommandExecutor {

    private final WaypointsPlugin plugin;
    private final WaypointManager manager;

    public WaypointCommand(WaypointsPlugin plugin, WaypointManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "set":
                if (args.length < 2) {
                    player.sendMessage("\u00a7cUsage: /wp set <name>");
                    return true;
                }
                String name = args[1];
                Waypoint wp = new Waypoint(name, player.getLocation());
                if (manager.addWaypoint(player.getUniqueId(), wp)) {
                    player.sendMessage("\u00a7a\u2714 Waypoint \u00a7e" + name + "\u00a7a set at your location!");
                } else {
                    player.sendMessage("\u00a7cYou have reached the maximum number of waypoints (" +
                            plugin.getConfig().getInt("max-waypoints-per-player", 10) + ")!");
                }
                break;

            case "delete":
            case "del":
            case "remove":
                if (args.length < 2) {
                    player.sendMessage("\u00a7cUsage: /wp delete <name>");
                    return true;
                }
                if (manager.removeWaypoint(player.getUniqueId(), args[1])) {
                    player.sendMessage("\u00a7a\u2714 Waypoint \u00a7e" + args[1] + "\u00a7a deleted!");
                } else {
                    player.sendMessage("\u00a7cWaypoint \u00a7e" + args[1] + "\u00a7c not found!");
                }
                break;

            case "list":
                Map<String, Waypoint> waypoints = manager.getWaypoints(player.getUniqueId());
                if (waypoints.isEmpty()) {
                    player.sendMessage("\u00a7eYou have no waypoints. Use \u00a7f/wp set <name>\u00a7e to add one!");
                } else {
                    player.sendMessage("\u00a7e\u00a7l=== Your Waypoints ===");
                    for (Waypoint w : waypoints.values()) {
                        int dist = -1;
                        if (w.getLocation() != null && w.getLocation().getWorld().equals(player.getWorld())) {
                            dist = (int) player.getLocation().distance(w.getLocation());
                        }
                        String distStr = dist >= 0 ? "\u00a77 (" + dist + "m)" : "\u00a77 (different world)";
                        player.sendMessage("\u00a7e\u25cf \u00a7f" + w.getName() +
                                "\u00a77 [" + (int)w.getX() + ", " + (int)w.getY() + ", " + (int)w.getZ() + "]" + distStr);
                    }
                }
                break;

            case "tp":
            case "goto":
                if (args.length < 2) {
                    player.sendMessage("\u00a7cUsage: /wp tp <name>");
                    return true;
                }
                Map<String, Waypoint> wps = manager.getWaypoints(player.getUniqueId());
                Waypoint target = wps.get(args[1]);
                if (target == null) {
                    player.sendMessage("\u00a7cWaypoint \u00a7e" + args[1] + "\u00a7c not found!");
                    return true;
                }
                if (target.getLocation() == null) {
                    player.sendMessage("\u00a7cCannot teleport - world not found!");
                    return true;
                }
                player.teleport(target.getLocation());
                player.sendMessage("\u00a7a\u2714 Teleported to \u00a7e" + target.getName() + "\u00a7a!");
                break;

            case "death":
                boolean current = manager.isDeathWaypointEnabled(player.getUniqueId());
                manager.setDeathWaypointEnabled(player.getUniqueId(), !current);
                if (!current) {
                    player.sendMessage("\u00a7a\u2714 Death waypoint \u00a7lenabled\u00a7a! A waypoint will be set when you die.");
                } else {
                    player.sendMessage("\u00a7c\u2716 Death waypoint \u00a7ldisabled\u00a7c.");
                }
                break;

            default:
                sendHelp(player);
        }

        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage("\u00a7e\u00a7l=== Waypoints ===");
        player.sendMessage("\u00a7e/wp set <name> \u00a7f- Set a waypoint at your location");
        player.sendMessage("\u00a7e/wp list \u00a7f- List all your waypoints");
        player.sendMessage("\u00a7e/wp delete <name> \u00a7f- Delete a waypoint");
        player.sendMessage("\u00a7e/wp tp <name> \u00a7f- Teleport to a waypoint");
        player.sendMessage("\u00a7e/wp death \u00a7f- Toggle death waypoint on/off");
    }
}
