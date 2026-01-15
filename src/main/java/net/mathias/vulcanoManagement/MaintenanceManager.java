package net.mathias.vulcanoManagement;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.*;

public class MaintenanceManager {

    private final VulcanoManagementPlugin plugin;
    private boolean enabled;
    private List<String> lines;
    private final Set<UUID> allowedPlayers = new HashSet<>();

    public MaintenanceManager(VulcanoManagementPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        FileConfiguration cfg = plugin.getConfig();

        this.enabled = cfg.getBoolean("maintenance.enabled", false);
        this.lines = new ArrayList<>(cfg.getStringList("maintenance.lines"));

        this.allowedPlayers.clear();
        List<String> rawAllowed = cfg.getStringList("maintenance.allowed-players");
        if (rawAllowed != null) {
            for (String s : rawAllowed) {
                try {
                    allowedPlayers.add(UUID.fromString(s));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        if (this.lines.isEmpty()) {
            this.lines.add("&8&m----------------------------------------");
            this.lines.add("&6&lVulcano&f&lSMP &8| &cWartungsarbeiten");
            this.lines.add("");
            this.lines.add("&7Der Server befindet sich aktuell in &cWartungen&7.");
            this.lines.add("&7Bitte versuche es in einigen Minuten erneut.");
            this.lines.add("");
            this.lines.add("&eDiscord: &fdiscord.gg/7RGfqhm9Mp");
            this.lines.add("&9Website: &fvulcanosmp.de");
            this.lines.add("&8&m----------------------------------------");
            save();
        }
    }

    public void save() {
        FileConfiguration cfg = plugin.getConfig();
        cfg.set("maintenance.enabled", enabled);
        cfg.set("maintenance.lines", lines);

        List<String> out = new ArrayList<>();
        for (UUID id : allowedPlayers) {
            out.add(id.toString());
        }
        cfg.set("maintenance.allowed-players", out);

        plugin.saveConfig();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        save();
    }

    public void addLine(String line) {
        this.lines.add(line);
        save();
    }

    public boolean removeLine(int index) {
        if (index < 0 || index >= lines.size()) return false;
        lines.remove(index);
        save();
        return true;
    }

    public List<String> getLines() {
        return new ArrayList<>(lines);
    }

    public String getKickMessage() {
        String joined = String.join("\n", lines);
        return ChatColor.translateAlternateColorCodes('&', joined);
    }


    public void addAllowed(UUID uuid) {
        if (uuid == null) return;
        allowedPlayers.add(uuid);
        save();
    }

    public void removeAllowed(UUID uuid) {
        if (uuid == null) return;
        allowedPlayers.remove(uuid);
        save();
    }

    public boolean isAllowed(UUID uuid) {
        if (uuid == null) return false;
        return allowedPlayers.contains(uuid);
    }

    public List<UUID> getAllowedPlayers() {
        return new ArrayList<>(allowedPlayers);
    }
}
