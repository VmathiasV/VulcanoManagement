package net.mathias.vulcanoManagement;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class JailManager {

    private final JavaPlugin pl;
    private final File file;
    private final YamlConfiguration cfg;
    private final Set<UUID> jailed = new HashSet<>();
    private final Set<String> allowed;

    public static class ObsiTask {
        public final int required;
        public int progress;

        public ObsiTask(int required, int progress) {
            this.required = required;
            this.progress = progress;
        }
    }

    private final Map<UUID, ObsiTask> tasks = new HashMap<>();
    private final List<Location> obsiBlocks = new ArrayList<>();

    private final Map<UUID, ItemStack[]> savedInventories = new HashMap<>();
    private final Map<UUID, ItemStack[]> savedArmor = new HashMap<>();
    private final Map<UUID, ItemStack> savedOffhand = new HashMap<>();
    private final Map<UUID, Location> savedLocations = new HashMap<>();

    public JailManager(JavaPlugin pl) {
        this.pl = pl;
        file = new File(pl.getDataFolder(), "jail.yml");
        if (!file.exists()) {
            try {
                pl.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException ignored) {}
        }
        cfg = YamlConfiguration.loadConfiguration(file);

        allowed = new HashSet<>(pl.getConfig().getStringList("jail.allowed-commands"));
        load();
    }

    private void load() {
        jailed.clear();
        tasks.clear();
        obsiBlocks.clear();

        for (String s : cfg.getStringList("jailed")) {
            try {
                jailed.add(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {}
        }

        ConfigurationSection ts = cfg.getConfigurationSection("tasks");
        if (ts != null) {
            for (String key : ts.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(key);
                    int req = ts.getInt(key + ".required", 0);
                    int prog = ts.getInt(key + ".progress", 0);
                    if (req > 0) {
                        tasks.put(id, new ObsiTask(req, prog));
                    }
                } catch (IllegalArgumentException ignored) {}
            }
        }

        for (String line : cfg.getStringList("obsidian-blocks")) {
            String[] parts = line.split(";");
            if (parts.length != 4) continue;
            World w = Bukkit.getWorld(parts[0]);
            if (w == null) continue;
            try {
                int x = Integer.parseInt(parts[1]);
                int y = Integer.parseInt(parts[2]);
                int z = Integer.parseInt(parts[3]);
                obsiBlocks.add(new Location(w, x, y, z));
            } catch (NumberFormatException ignored) {}
        }
    }

    public void save() {
        List<String> out = new ArrayList<>();
        for (UUID id : jailed) out.add(id.toString());
        cfg.set("jailed", out);

        cfg.set("tasks", null);
        for (Map.Entry<UUID, ObsiTask> e : tasks.entrySet()) {
            String base = "tasks." + e.getKey();
            cfg.set(base + ".required", e.getValue().required);
            cfg.set(base + ".progress", e.getValue().progress);
        }

        List<String> list = new ArrayList<>();
        for (Location loc : obsiBlocks) {
            if (loc.getWorld() == null) continue;
            list.add(loc.getWorld().getName() + ";" +
                    loc.getBlockX() + ";" +
                    loc.getBlockY() + ";" +
                    loc.getBlockZ());
        }
        cfg.set("obsidian-blocks", list);

        try {
            cfg.save(file);
        } catch (IOException ignored) {}
    }

    public boolean toggleJail(UUID id) {
        boolean on = jailed.add(id);
        if (!on) jailed.remove(id);
        save();
        return on;
    }

    public void jail(UUID id) {
        if (jailed.add(id)) {
            save();
        }
    }

    public void unjail(UUID id) {
        jailed.remove(id);
        save();
    }

    public boolean isJailed(UUID id) {
        return jailed.contains(id);
    }

    /** Für /jail list – Liste aller aktuell gejailten Spieler */
    public Set<UUID> getJailed() {
        return Collections.unmodifiableSet(jailed);
    }

    public Location getJailLocation() {
        String w = pl.getConfig().getString("jail.world", "WorkInProgress");
        double x = pl.getConfig().getDouble("jail.x", 0);
        double y = pl.getConfig().getDouble("jail.y", 80);
        double z = pl.getConfig().getDouble("jail.z", 0);
        float yaw = (float) pl.getConfig().getDouble("jail.yaw", 0);
        float pitch = (float) pl.getConfig().getDouble("jail.pitch", 0);
        World world = Bukkit.getWorld(w);
        if (world == null) world = Bukkit.getWorlds().get(0);
        return new Location(world, x, y, z, yaw, pitch);
    }

    public boolean isAllowed(String cmd) {
        return allowed.contains(cmd);
    }



    public void addObsidianBlock(Location loc) {
        Location b = loc.getBlock().getLocation();
        obsiBlocks.add(b);
        save();
    }

    public List<Location> getObsidianBlocks() {
        return Collections.unmodifiableList(obsiBlocks);
    }

    public void clearObsidianBlocks() {
        obsiBlocks.clear();
        save();
    }

    public boolean isObsidianBlock(Location loc) {
        Location b = loc.getBlock().getLocation();
        for (Location l : obsiBlocks) {
            if (l.equals(b)) return true;
        }
        return false;
    }


    public boolean hasTask(UUID id) {
        return tasks.containsKey(id);
    }

    public ObsiTask getTask(UUID id) {
        return tasks.get(id);
    }

    public void startTask(UUID id, int required) {
        tasks.put(id, new ObsiTask(required, 0));
        jailed.add(id);
        save();
    }

    public int incrementTask(UUID id) {
        ObsiTask t = tasks.get(id);
        if (t == null) return -1;
        t.progress++;
        save();
        return t.progress;
    }

    public void clearTask(UUID id) {
        tasks.remove(id);
        save();
    }



    public void savePlayerState(Player p) {
        UUID id = p.getUniqueId();
        if (!savedInventories.containsKey(id)) {
            savedInventories.put(id, p.getInventory().getContents());
            savedArmor.put(id, p.getInventory().getArmorContents());
            savedOffhand.put(id, p.getInventory().getItemInOffHand());
            savedLocations.put(id, p.getLocation());
        }
    }

    public void applyObsiInventory(Player p, ItemStack pickaxe) {
        savePlayerState(p);
        p.getInventory().clear();
        p.getInventory().setArmorContents(new ItemStack[4]);
        p.getInventory().setItemInOffHand(null);
        p.getInventory().addItem(pickaxe);
    }

    public void restorePlayerState(Player p) {
        UUID id = p.getUniqueId();
        ItemStack[] inv = savedInventories.remove(id);
        ItemStack[] armor = savedArmor.remove(id);
        ItemStack off = savedOffhand.remove(id);
        Location loc = savedLocations.remove(id);

        if (inv != null) {
            p.getInventory().setContents(inv);
        }
        if (armor != null) {
            p.getInventory().setArmorContents(armor);
        }
        if (off != null) {
            p.getInventory().setItemInOffHand(off);
        }
        if (loc != null && loc.getWorld() != null) {
            p.teleport(loc);
        }
    }
}
