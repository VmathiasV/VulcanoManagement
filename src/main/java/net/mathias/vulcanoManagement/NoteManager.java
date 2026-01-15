package net.mathias.vulcanoManagement;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class NoteManager {

    public record Note(String by, String text, long time) {}

    private final VulcanoManagementPlugin pl;
    private final Map<UUID, List<Note>> notes = new HashMap<>();

    private File file;
    private YamlConfiguration cfg;

    public NoteManager(VulcanoManagementPlugin pl) {
        this.pl = pl;
        load();
    }

    public void addNote(UUID target, String by, String text) {
        notes.computeIfAbsent(target, k -> new ArrayList<>())
                .add(new Note(by, text, System.currentTimeMillis()));
        save();
    }

    public List<Note> getNotes(UUID target) {
        return notes.getOrDefault(target, Collections.emptyList());
    }

    public void clearNotes(UUID target) {
        notes.remove(target);
        save();
    }

    public void load() {
        file = new File(pl.getDataFolder(), "notes.yml");
        if (!file.exists()) {
            try {
                pl.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException ignored) {}
        }

        cfg = YamlConfiguration.loadConfiguration(file);
        notes.clear();

        if (!cfg.contains("notes")) return;

        var section = cfg.getConfigurationSection("notes");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                List<Map<?, ?>> list = cfg.getMapList("notes." + key);
                List<Note> nList = new ArrayList<>();

                for (Map<?, ?> m : list) {
                    Object byObj = m.get("by");
                    Object textObj = m.get("text");
                    Object timeObj = m.get("time");

                    String by = byObj == null ? "unknown" : String.valueOf(byObj);
                    String text = textObj == null ? "" : String.valueOf(textObj);

                    long time = 0L;
                    if (timeObj instanceof Number num) {
                        time = num.longValue();
                    } else if (timeObj != null) {
                        try {
                            time = Long.parseLong(String.valueOf(timeObj));
                        } catch (NumberFormatException ignored) {}
                    }

                    nList.add(new Note(by, text, time));
                }

                notes.put(id, nList);
            } catch (Exception ignored) {}
        }
    }

    public void save() {
        if (cfg == null) cfg = new YamlConfiguration();
        cfg.set("notes", null);

        for (var e : notes.entrySet()) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Note n : e.getValue()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("by", n.by());
                m.put("text", n.text());
                m.put("time", n.time());
                out.add(m);
            }
            cfg.set("notes." + e.getKey(), out);
        }

        try {
            cfg.save(file);
        } catch (IOException ignored) {}
    }
}
