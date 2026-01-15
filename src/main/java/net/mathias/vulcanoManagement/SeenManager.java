package net.mathias.vulcanoManagement;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

public class SeenManager {

    private final File file;
    private final YamlConfiguration cfg;
    private final Map<UUID, SeenData> data = new HashMap<>();
    private final SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy HH:mm");

    public SeenManager(JavaPlugin pl) {
        file = new File(pl.getDataFolder(), "seen.yml");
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
        data.clear();
        if (!cfg.contains("seen")) return;

        for (String k : cfg.getConfigurationSection("seen").getKeys(false)) {
            UUID id = UUID.fromString(k);
            String world = cfg.getString("seen." + k + ".world", "-");
            String lastJoin = cfg.getString("seen." + k + ".lastJoin", "-");
            String lastQuit = cfg.getString("seen." + k + ".lastQuit", "-");
            data.put(id, new SeenData(world, lastJoin, lastQuit));
        }
    }

    public void save() {
        cfg.set("seen", null);
        for (Map.Entry<UUID, SeenData> e : data.entrySet()) {
            String k = e.getKey().toString();
            cfg.set("seen." + k + ".world", e.getValue().world);
            cfg.set("seen." + k + ".lastJoin", e.getValue().lastJoin);
            cfg.set("seen." + k + ".lastQuit", e.getValue().lastQuit);
        }
        try { cfg.save(file); } catch (IOException ignored) {}
    }

    public void updateJoin(Player p) {
        UUID id = p.getUniqueId();
        SeenData d = data.computeIfAbsent(id, x -> new SeenData("-", "-", "-"));
        d.world = p.getWorld().getName();
        d.lastJoin = df.format(new Date());
        save();
    }

    public void updateQuit(Player p) {
        UUID id = p.getUniqueId();
        SeenData d = data.computeIfAbsent(id, x -> new SeenData("-", "-", "-"));
        d.world = p.getWorld().getName();
        d.lastQuit = df.format(new Date());
        save();
    }

    public SeenData get(UUID id) {
        return data.get(id);
    }

    public static class SeenData {
        public String world;
        public String lastJoin;
        public String lastQuit;
        public SeenData(String world, String lastJoin, String lastQuit) {
            this.world = world;
            this.lastJoin = lastJoin;
            this.lastQuit = lastQuit;
        }
    }
}
