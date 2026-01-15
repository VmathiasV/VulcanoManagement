package net.mathias.vulcanoManagement;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class ReportManager {

    public enum Status { OPEN, CLOSED }

    public record Report(String id, UUID reporter, UUID target, String reason, long created, Status status) {
        public String time() {
            return new Date(created).toString();
        }
    }

    private final VulcanoManagementPlugin pl;
    private final File file;
    private final YamlConfiguration yml;

    private final List<Report> reports = new CopyOnWriteArrayList<>();

    public ReportManager(VulcanoManagementPlugin pl) {
        this.pl = pl;
        this.file = new File(pl.getDataFolder(), "reports.yml");
        this.yml = YamlConfiguration.loadConfiguration(file);
        load();
    }

    public void addReport(UUID reporter, UUID target, String reason) {
        String id = genId();
        Report r = new Report(id, reporter, target, reason, System.currentTimeMillis(), Status.OPEN);
        reports.add(r);
        save();
    }

    public List<Report> getReports(Status filter) {
        List<Report> out = new ArrayList<>();
        for (Report r : reports) {
            if (filter == null || r.status == filter) out.add(r);
        }
        out.sort(Comparator.comparingLong(Report::created).reversed());
        return out;
    }

    public Report getById(String id) {
        for (Report r : reports) if (r.id.equalsIgnoreCase(id)) return r;
        return null;
    }

    public void setStatus(String id, Status st) {
        for (int i = 0; i < reports.size(); i++) {
            Report r = reports.get(i);
            if (!r.id.equalsIgnoreCase(id)) continue;
            reports.set(i, new Report(r.id, r.reporter, r.target, r.reason, r.created, st));
            break;
        }
        save();
    }

    public void delete(String id) {
        reports.removeIf(r -> r.id.equalsIgnoreCase(id));
        save();
    }

    private void load() {
        reports.clear();
        if (!yml.isConfigurationSection("reports")) return;

        for (String id : Objects.requireNonNull(yml.getConfigurationSection("reports")).getKeys(false)) {
            String base = "reports." + id + ".";
            UUID reporter = UUID.fromString(yml.getString(base + "reporter"));
            UUID target = UUID.fromString(yml.getString(base + "target"));
            String reason = yml.getString(base + "reason", "-");
            long created = yml.getLong(base + "created");
            Status st = Status.valueOf(yml.getString(base + "status", "OPEN"));
            reports.add(new Report(id, reporter, target, reason, created, st));
        }
    }

    public void save() {
        yml.set("reports", null);
        for (Report r : reports) {
            String base = "reports." + r.id + ".";
            yml.set(base + "reporter", r.reporter.toString());
            yml.set(base + "target", r.target.toString());
            yml.set(base + "reason", r.reason);
            yml.set(base + "created", r.created);
            yml.set(base + "status", r.status.name());
        }
        try { yml.save(file); } catch (Exception ignored) {}
    }

    private String genId() {
        return Long.toString(System.currentTimeMillis(), 36).substring(6).toUpperCase(Locale.ROOT);
    }

    public String name(UUID id) {
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        return op.getName() == null ? id.toString().substring(0, 8) : op.getName();
    }
}
