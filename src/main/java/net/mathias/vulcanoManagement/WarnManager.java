package net.mathias.vulcanoManagement;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class WarnManager {

    private final File file;
    private final YamlConfiguration cfg;
    private final Map<UUID, List<Warn>> warns = new HashMap<>();

    public WarnManager(JavaPlugin pl) {
        file = new File(pl.getDataFolder(), "warnings.yml");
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
        warns.clear();
        if (!cfg.contains("warnings")) return;

        for (String k : cfg.getConfigurationSection("warnings").getKeys(false)) {
            UUID id = UUID.fromString(k);
            List<Warn> list = new ArrayList<>();
            for (String idx : cfg.getConfigurationSection("warnings." + k).getKeys(false)) {
                String base = "warnings." + k + "." + idx + ".";
                String by = cfg.getString(base + "by", "-");
                String reason = cfg.getString(base + "reason", "-");
                long time = cfg.getLong(base + "time", System.currentTimeMillis());
                list.add(new Warn(by, reason, time));
            }
            warns.put(id, list);
        }
    }

    public void save() {
        cfg.set("warnings", null);
        for (Map.Entry<UUID, List<Warn>> e : warns.entrySet()) {
            String k = e.getKey().toString();
            int i = 0;
            for (Warn w : e.getValue()) {
                String base = "warnings." + k + "." + (i++) + ".";
                cfg.set(base + "by", w.by);
                cfg.set(base + "reason", w.reason);
                cfg.set(base + "time", w.time);
            }
        }
        try { cfg.save(file); } catch (IOException ignored) {}
    }

    public int addWarn(UUID id, String by, String reason) {
        List<Warn> list = warns.computeIfAbsent(id, x -> new ArrayList<>());
        list.add(new Warn(by, reason, System.currentTimeMillis()));
        save();
        return list.size();
    }

    public void clearWarns(UUID id) {
        warns.remove(id);
        save();
    }

    static class Warn {
        String by;
        String reason;
        long time;
        Warn(String by, String reason, long time) {
            this.by = by;
            this.reason = reason;
            this.time = time;
        }
    }
}
