package com.waypoints.plugin;

import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class WaypointManager {

    private final WaypointsPlugin plugin;
    private final Map<UUID, Map<String, Waypoint>> playerWaypoints = new HashMap<>();
    private final Map<UUID, Boolean> deathWaypointEnabled = new HashMap<>();
    private final Map<UUID, Map<String, ArmorStand>> flagEntities = new HashMap<>();
    private BukkitTask updateTask;
    private File dataFolder;

    public WaypointManager(WaypointsPlugin plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "players");
        this.dataFolder.mkdirs();
        loadAllPlayers();
        startUpdateTask();
    }

    private void startUpdateTask() {
        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                updateFlags(player);
            }
        }, 0L, 10L);
    }

    public void updateFlags(Player player) {
        UUID uuid = player.getUniqueId();
        Map<String, Waypoint> waypoints = playerWaypoints.getOrDefault(uuid, new HashMap<>());
        Map<String, ArmorStand> stands = flagEntities.computeIfAbsent(uuid, k -> new HashMap<>());

        int renderDistance = plugin.getConfig().getInt("flag-render-distance", 100);

        // Remove stands for deleted waypoints
        stands.entrySet().removeIf(entry -> {
            if (!waypoints.containsKey(entry.getKey())) {
                entry.getValue().remove();
                return true;
            }
            return false;
        });

        for (Map.Entry<String, Waypoint> entry : waypoints.entrySet()) {
            String name = entry.getKey();
            Waypoint wp = entry.getValue();
            Location wpLoc = wp.getLocation();

            if (wpLoc == null || !wpLoc.getWorld().equals(player.getWorld())) {
                // Remove stand if in different world
                if (stands.containsKey(name)) {
                    stands.get(name).remove();
                    stands.remove(name);
                }
                continue;
            }

            double distance = player.getLocation().distance(wpLoc);

            if (distance > renderDistance) {
                if (stands.containsKey(name)) {
                    stands.get(name).remove();
                    stands.remove(name);
                }
                continue;
            }

            // Calculate flag position - always above the waypoint, visible from afar
            Location flagLoc;
            if (distance > 10) {
                // Show flag floating above, projected toward waypoint
                double dx = wpLoc.getX() - player.getLocation().getX();
                double dz = wpLoc.getZ() - player.getLocation().getZ();
                double len = Math.sqrt(dx * dx + dz * dz);
                double scale = Math.min(distance, 8) / len;
                flagLoc = player.getLocation().clone().add(dx * scale, 2.5, dz * scale);
            } else {
                flagLoc = wpLoc.clone().add(0, 2.5, 0);
            }

            int dist = (int) distance;
            String label = "\u00a7e\u00a7l" + wp.getName() + "\u00a7r\n\u00a7f" + dist + "m";

            ArmorStand stand = stands.get(name);
            if (stand == null || stand.isDead()) {
                stand = (ArmorStand) player.getWorld().spawnEntity(flagLoc, EntityType.ARMOR_STAND);
                stand.setVisible(false);
                stand.setGravity(false);
                stand.setSmall(true);
                stand.setCustomNameVisible(true);
                stand.setInvulnerable(true);
                stand.setPersistent(false);
                stand.addScoreboardTag("waypoint_flag");
                stands.put(name, stand);
            }

            stand.setCustomName(label);
            stand.teleport(flagLoc);
        }
    }

    public boolean addWaypoint(UUID uuid, Waypoint waypoint) {
        int max = plugin.getConfig().getInt("max-waypoints-per-player", 10);
        Map<String, Waypoint> waypoints = playerWaypoints.computeIfAbsent(uuid, k -> new HashMap<>());
        if (waypoints.size() >= max && !waypoints.containsKey(waypoint.getName())) {
            return false;
        }
        waypoints.put(waypoint.getName(), waypoint);
        savePlayer(uuid);
        return true;
    }

    public boolean removeWaypoint(UUID uuid, String name) {
        Map<String, Waypoint> waypoints = playerWaypoints.get(uuid);
        if (waypoints == null || !waypoints.containsKey(name)) return false;
        waypoints.remove(name);
        // Remove flag entity
        Map<String, ArmorStand> stands = flagEntities.get(uuid);
        if (stands != null && stands.containsKey(name)) {
            stands.get(name).remove();
            stands.remove(name);
        }
        savePlayer(uuid);
        return true;
    }

    public Map<String, Waypoint> getWaypoints(UUID uuid) {
        return playerWaypoints.getOrDefault(uuid, new HashMap<>());
    }

    public boolean isDeathWaypointEnabled(UUID uuid) {
        return deathWaypointEnabled.getOrDefault(uuid,
                plugin.getConfig().getBoolean("death-waypoint-enabled-by-default", false));
    }

    public void setDeathWaypointEnabled(UUID uuid, boolean enabled) {
        deathWaypointEnabled.put(uuid, enabled);
        savePlayer(uuid);
    }

    public void onPlayerJoin(Player player) {
        loadPlayer(player.getUniqueId());
    }

    public void onPlayerQuit(Player player) {
        UUID uuid = player.getUniqueId();
        // Remove all flag entities
        Map<String, ArmorStand> stands = flagEntities.remove(uuid);
        if (stands != null) {
            stands.values().forEach(ArmorStand::remove);
        }
    }

    private void savePlayer(UUID uuid) {
        File file = new File(dataFolder, uuid.toString() + ".yml");
        YamlConfiguration config = new YamlConfiguration();
        Map<String, Waypoint> waypoints = playerWaypoints.getOrDefault(uuid, new HashMap<>());
        for (Map.Entry<String, Waypoint> entry : waypoints.entrySet()) {
            config.set("waypoints." + entry.getKey(), entry.getValue().toConfigString());
        }
        config.set("death-waypoint", deathWaypointEnabled.getOrDefault(uuid,
                plugin.getConfig().getBoolean("death-waypoint-enabled-by-default", false)));
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save waypoints for " + uuid);
        }
    }

    private void loadPlayer(UUID uuid) {
        File file = new File(dataFolder, uuid.toString() + ".yml");
        if (!file.exists()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        Map<String, Waypoint> waypoints = new HashMap<>();
        if (config.getConfigurationSection("waypoints") != null) {
            for (String name : config.getConfigurationSection("waypoints").getKeys(false)) {
                String data = config.getString("waypoints." + name);
                waypoints.put(name, Waypoint.fromConfigString(name, data));
            }
        }
        playerWaypoints.put(uuid, waypoints);
        deathWaypointEnabled.put(uuid, config.getBoolean("death-waypoint", false));
    }

    private void loadAllPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            loadPlayer(player.getUniqueId());
        }
    }

    public void cleanup() {
        if (updateTask != null) updateTask.cancel();
        for (Map<String, ArmorStand> stands : flagEntities.values()) {
            stands.values().forEach(ArmorStand::remove);
        }
    }
}
