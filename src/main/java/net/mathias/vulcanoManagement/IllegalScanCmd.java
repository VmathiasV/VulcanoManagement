package net.mathias.vulcanoManagement;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class IllegalScanCmd implements CommandExecutor {

    private final VulcanoManagementPlugin pl;

    public IllegalScanCmd(VulcanoManagementPlugin pl) {
        this.pl = pl;
    }

    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!pl.perm(s, "vulcano.illegalscan")) return true;
        if (a.length < 1) {
            s.sendMessage(pl.pfx() + pl.c("&cUsage: /illegalscan NAME"));
            return true;
        }

        Player t = Bukkit.getPlayerExact(a[0]);
        if (t == null) {
            s.sendMessage(pl.pfx() + pl.c("&cSpieler nicht online."));
            return true;
        }

        List<String> raw = pl.getConfig().getStringList("illegal-items");
        Set<Material> illegal = new HashSet<>();
        for (String r : raw) {
            Material m = Material.matchMaterial(r);
            if (m != null) illegal.add(m);
        }

        if (illegal.isEmpty()) {
            s.sendMessage(pl.pfx() + pl.c("&cKeine illegal-items in config gesetzt."));
            return true;
        }

        Map<Material, Integer> found = new LinkedHashMap<>();
        for (ItemStack it : t.getInventory().getContents()) {
            if (it == null || it.getType().isAir()) continue;
            if (!illegal.contains(it.getType())) continue;
            found.merge(it.getType(), it.getAmount(), Integer::sum);
        }

        if (found.isEmpty()) {
            s.sendMessage(pl.pfx() + pl.c("&aKeine illegalen Items bei &f" + t.getName()));
            return true;
        }

        s.sendMessage(pl.pfx() + pl.c("&cIllegale Items bei &f" + t.getName() + "&c:"));
        for (var e : found.entrySet()) {
            s.sendMessage(pl.c("&7- &f" + e.getKey().name() + " &8x&e" + e.getValue()));
        }
        return true;
    }
}
