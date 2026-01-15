package net.mathias.vulcanoManagement;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

public class HistoryManager {

    private final File file;
    private final YamlConfiguration cfg;
    private final Map<UUID, LinkedList<Entry>> hist = new HashMap<>();
    private final SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy HH:mm");

    public HistoryManager(JavaPlugin pl) {
        file = new File(pl.getDataFolder(), "history.yml");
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
        hist.clear();
        if (!cfg.contains("history")) return;

        for (String k : cfg.getConfigurationSection("history").getKeys(false)) {
            UUID id = UUID.fromString(k);
            LinkedList<Entry> list = new LinkedList<>();
            for (String idx : cfg.getConfigurationSection("history." + k).getKeys(false)) {
                String base = "history." + k + "." + idx + ".";
                String type = cfg.getString(base + "type", "-");
                String by = cfg.getString(base + "by", "-");
                long dur = cfg.getLong(base + "duration", 0);
                String reason = cfg.getString(base + "reason", "-");
                String time = cfg.getString(base + "time", "-");
                list.add(new Entry(type, by, dur, reason, time));
            }
            hist.put(id, list);
        }
    }

    public void save() {
        cfg.set("history", null);
        for (Map.Entry<UUID, LinkedList<Entry>> e : hist.entrySet()) {
            String k = e.getKey().toString();
            int i = 0;
            for (Entry en : e.getValue()) {
                String base = "history." + k + "." + (i++) + ".";
                cfg.set(base + "type", en.type);
                cfg.set(base + "by", en.by);
                cfg.set(base + "duration", en.duration);
                cfg.set(base + "reason", en.reason);
                cfg.set(base + "time", en.time);
            }
        }
        try { cfg.save(file); } catch (IOException ignored) {}
    }

    public void add(UUID id, String type, String by, long duration, String reason) {
        LinkedList<Entry> list = hist.computeIfAbsent(id, x -> new LinkedList<>());
        list.addFirst(new Entry(type, by, duration, reason, df.format(new Date())));
        while (list.size() > 50) list.removeLast();
        save();
    }

    public List<Entry> get(UUID id) {
        return hist.getOrDefault(id, new LinkedList<>());
    }

    public static class Entry {
        public String type;
        public String by;
        public long duration;
        public String reason;
        public String time;
        public Entry(String type, String by, long duration, String reason, String time) {
            this.type = type;
            this.by = by;
            this.duration = duration;
            this.reason = reason;
            this.time = time;
        }
    }
}
