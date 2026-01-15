package net.mathias.vulcanoManagement;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;

public class MaintenanceListener implements Listener {

    private final MaintenanceManager mm;

    public MaintenanceListener(MaintenanceManager mm) {
        this.mm = mm;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLogin(PlayerLoginEvent e) {
        if (!mm.isEnabled()) return;

        Player p = e.getPlayer();

        if (p.hasPermission("vulcano.wartung.bypass") || p.isOp() ||
                mm.isAllowed(p.getUniqueId())) {
            return;
        }

        e.disallow(PlayerLoginEvent.Result.KICK_OTHER, mm.getKickMessage());
    }
}
