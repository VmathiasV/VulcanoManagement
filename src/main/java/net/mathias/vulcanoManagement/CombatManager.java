package net.mathias.vulcanoManagement;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CombatManager {

    private final VulcanoManagementPlugin pl;
    private final Map<UUID, Long> until = new ConcurrentHashMap<>();
    private final int tagSec;

    public CombatManager(VulcanoManagementPlugin pl) {
        this.pl = pl;
        this.tagSec = pl.getConfig().getInt("combatlog.tag-seconds", 15);
    }

    public void tag(Player p) {
        until.put(p.getUniqueId(), System.currentTimeMillis() + tagSec * 1000L);
    }

    public boolean inCombat(UUID id) {
        Long u = until.get(id);
        return u != null && u > System.currentTimeMillis();
    }

    public long left(UUID id) {
        Long u = until.get(id);
        if (u == null) return 0;
        return Math.max(0, u - System.currentTimeMillis());
    }

    public void clear(UUID id) {
        until.remove(id);
    }
}
