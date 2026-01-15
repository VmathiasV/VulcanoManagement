package net.mathias.vulcanoManagement;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PunishManager {

    private final File file;
    private final YamlConfiguration cfg;
    private final Map<UUID, Mute> mutes = new HashMap<>();

    public PunishManager(JavaPlugin pl) {
        file = new File(pl.getDataFolder(), "mutes.yml");
        if (!file.exists()) {
            try {
                pl.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException ignored) {}
        }
        cfg = YamlConfiguration.loadConfiguration(file);
        load();
    }

    private void load() {
        mutes.clear();
        if (!cfg.contains("mutes")) return;

        for (String k : cfg.getConfigurationSection("mutes").getKeys(false)) {
            UUID id = UUID.fromString(k);
            long until = cfg.getLong("mutes." + k + ".until");
            String by = cfg.getString("mutes." + k + ".by", "console");
            String reason = cfg.getString("mutes." + k + ".reason", "-");
            mutes.put(id, new Mute(until, by, reason));
        }
    }

    public void save() {
        cfg.set("mutes", null);
        for (Map.Entry<UUID, Mute> e : mutes.entrySet()) {
            String k = e.getKey().toString();
            cfg.set("mutes." + k + ".until", e.getValue().until);
            cfg.set("mutes." + k + ".by", e.getValue().by);
            cfg.set("mutes." + k + ".reason", e.getValue().reason);
        }
        try { cfg.save(file); } catch (IOException ignored) {}
    }

    public void mute(UUID id, long dur, String by, String reason) {
        long until = dur < 0 ? -1 : System.currentTimeMillis() + dur;
        mutes.put(id, new Mute(until, by, reason));
        save();
    }

    public void unmute(UUID id) {
        mutes.remove(id);
        save();
    }

    public boolean isMuted(UUID id) {
        Mute m = mutes.get(id);
        if (m == null) return false;
        if (m.until < 0) return true;
        if (System.currentTimeMillis() >= m.until) {
            mutes.remove(id);
            save();
            return false;
        }
        return true;
    }

    public long left(UUID id) {
        Mute m = mutes.get(id);
        if (m == null) return 0;
        if (m.until < 0) return -1;
        long l = m.until - System.currentTimeMillis();
        return Math.max(l, 0);
    }

    public Mute getMute(UUID id) {
        return mutes.get(id);
    }

    public static class Mute {
        public long until;
        public String by;
        public String reason;
        public Mute(long until, String by, String reason) {
            this.until = until;
            this.by = by;
            this.reason = reason;
        }
    }
}
