package net.mathias.vulcanoManagement;

import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;

public class AltManager {

    private final JavaPlugin pl;
    private final File file;
    private final YamlConfiguration cfg;

    public AltManager(JavaPlugin pl) {
        this.pl = pl;
        file = new File(pl.getDataFolder(), "alts.yml");
        if (!file.exists()) {
            try { pl.getDataFolder().mkdirs(); file.createNewFile(); } catch (IOException ignored) {}
        }
        cfg = YamlConfiguration.loadConfiguration(file);
    }

    public void onJoinCheck(Player p, Consumer<String> staffAlert) {
        String ip = p.getAddress() == null ? "unknown" : p.getAddress().getAddress().getHostAddress();
        UUID id = p.getUniqueId();

        String ipBase = "ips." + ip;
        List<String> uuids = cfg.getStringList(ipBase + ".uuids");
        if (!uuids.contains(id.toString())) uuids.add(id.toString());
        cfg.set(ipBase + ".uuids", uuids);
        cfg.set(ipBase + ".lastName." + id, p.getName());
        cfg.set(ipBase + ".lastSeen." + id, System.currentTimeMillis());

        String uBase = "uuids." + id;
        List<String> ips = cfg.getStringList(uBase + ".ips");
        if (!ips.contains(ip)) ips.add(ip);
        cfg.set(uBase + ".ips", ips);
        cfg.set(uBase + ".lastIp", ip);
        cfg.set(uBase + ".lastName", p.getName());
        cfg.set(uBase + ".lastSeen", System.currentTimeMillis());

        save();

        if (uuids.size() > 1) {
            staffAlert.accept("&eAlt-Alert: &f" + p.getName() + " &7nutzt IP mit &e" + uuids.size() + " &7Accounts.");
        }

        for (String u : uuids) {
            OfflinePlayer op = Bukkit.getOfflinePlayer(UUID.fromString(u));
            if (op.getName() != null && Bukkit.getBanList(BanList.Type.NAME).isBanned(op.getName())) {
                staffAlert.accept("&cAlt-Alert: &f" + p.getName() + " &7hat gebannte Alt: &f" + op.getName());
                break;
            }
        }
    }

    public AltInfo getAltInfo(UUID base) {
        Set<UUID> out = new LinkedHashSet<>();
        List<String> baseIps = cfg.getStringList("uuids." + base + ".ips");

        for (String ip : baseIps) {
            for (String u : cfg.getStringList("ips." + ip + ".uuids")) {
                out.add(UUID.fromString(u));
            }
        }

        List<AltEntry> entries = new ArrayList<>();
        for (UUID id : out) {
            String uBase = "uuids." + id;
            String name = cfg.getString(uBase + ".lastName", id.toString().substring(0,8));
            String lastIp = cfg.getString(uBase + ".lastIp", "?");
            long lastSeen = cfg.getLong(uBase + ".lastSeen", 0);
            boolean banned = name != null && Bukkit.getBanList(BanList.Type.NAME).isBanned(name);
            entries.add(new AltEntry(id, name, lastIp, lastSeen, banned));
        }

        entries.sort((a,b) -> Long.compare(b.lastSeen, a.lastSeen));
        return new AltInfo(baseIps, entries);
    }

    public void save() {
        try { cfg.save(file); } catch (IOException ignored) {}
    }

    public record AltInfo(List<String> ips, List<AltEntry> entries) {}
    public record AltEntry(UUID uuid, String name, String lastIp, long lastSeen, boolean banned) {}
}
