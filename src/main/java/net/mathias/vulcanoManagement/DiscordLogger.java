package net.mathias.vulcanoManagement;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class DiscordLogger {

    private final JavaPlugin pl;
    private final String webhook;
    private final boolean enabled;

    public DiscordLogger(JavaPlugin pl) {
        this.pl = pl;
        this.webhook = pl.getConfig().getString("discord.webhook", "");
        this.enabled = pl.getConfig().getBoolean("discord.enabled", false) && webhook != null && !webhook.isEmpty();
    }

    public void log(String type, String target, String by, String duration, String reason) {
        if (!enabled) return;

        String content = "**" + type + "** | " + target + " | by " + by +
                (duration == null || duration.equals("-") ? "" : " | " + duration) +
                (reason == null || reason.equals("-") ? "" : " | " + reason);

        Bukkit.getScheduler().runTaskAsynchronously(pl, () -> {
            try {
                URL url = new URL(webhook);
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setRequestMethod("POST");
                con.setRequestProperty("Content-Type", "application/json");
                con.setDoOutput(true);

                String json = "{\"content\":\"" + content.replace("\"", "\\\"") + "\"}";
                try (OutputStream os = con.getOutputStream()) {
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                }
                con.getInputStream().close();
            } catch (Exception ignored) {}
        });
    }
}
