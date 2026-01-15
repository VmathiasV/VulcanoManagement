package net.mathias.vulcanoManagement;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class StaffModeManager {

    private final VulcanoManagementPlugin pl;
    private final Set<UUID> vanished;

    private final Map<UUID, StaffInv> saved = new HashMap<>();
    private final Set<UUID> active = new HashSet<>();

    public StaffModeManager(VulcanoManagementPlugin pl, Set<UUID> vanished) {
        this.pl = pl;
        this.vanished = vanished;
    }

    public boolean toggle(Player p) {
        UUID id = p.getUniqueId();
        boolean on = active.add(id);
        if (!on) {
            active.remove(id);
            restore(p);
            return false;
        }
        saveInv(p);
        giveTools(p);
        return true;
    }

    private void saveInv(Player p) {
        saved.put(p.getUniqueId(),
                new StaffInv(p.getInventory().getContents(), p.getInventory().getArmorContents(), p.getExp(), p.getLevel()));
        p.getInventory().clear();
        p.getInventory().setArmorContents(null);
    }

    private void restore(Player p) {
        StaffInv si = saved.remove(p.getUniqueId());
        if (si == null) return;
        p.getInventory().setContents(si.contents);
        p.getInventory().setArmorContents(si.armor);
        p.setExp(si.exp);
        p.setLevel(si.level);
    }

    private void giveTools(Player p) {
        p.getInventory().setItem(0, tool(Material.SPYGLASS, "&bInspect-Tool"));
        p.getInventory().setItem(1, tool(Material.BLAZE_ROD, "&dVanish-Rod"));
        p.getInventory().setItem(2, tool(Material.COMPASS, "&eTP-Compass"));
        p.getInventory().setItem(8, tool(Material.BOOK, "&cReports"));
    }

    private ItemStack tool(Material m, String n) {
        ItemStack it = new ItemStack(m);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(pl.c(n));
        it.setItemMeta(im);
        return it;
    }

    public void handleToolUse(PlayerInteractEvent e, Player p) {
        if (!active.contains(p.getUniqueId())) return;

        ItemStack it = e.getItem();
        if (it == null || !it.hasItemMeta()) return;

        String name = ChatColor.stripColor(it.getItemMeta().getDisplayName());
        if (name == null) return;

        if (name.contains("Inspect")) {
            Player t = nearest(p);
            if (t == null) {
                p.sendMessage(pl.pfx() + pl.c("&cKein Spieler in der Nähe."));
                return;
            }
            Bukkit.dispatchCommand(p, "invsee " + t.getName());
            return;
        }

        if (name.contains("Vanish")) {
            Bukkit.dispatchCommand(p, "v");
            return;
        }

        if (name.contains("TP")) {
            Player t = nearest(p);
            if (t == null) {
                p.sendMessage(pl.pfx() + pl.c("&cKein Spieler in der Nähe."));
                return;
            }
            p.teleport(t.getLocation());
            p.sendMessage(pl.pfx() + pl.c("&aTeleportiert zu &f" + t.getName()));
            return;
        }

        if (name.contains("Reports")) {
            Bukkit.dispatchCommand(p, "reports");
        }
    }
    public boolean isActive(Player p) {
        return active.contains(p.getUniqueId());
    }

    private Player nearest(Player p) {
        double best = 999999;
        Player bestP = null;
        for (Player o : Bukkit.getOnlinePlayers()) {
            if (o.equals(p)) continue;
            if (!o.getWorld().equals(p.getWorld())) continue;
            double d = o.getLocation().distanceSquared(p.getLocation());
            if (d < best) {
                best = d;
                bestP = o;
            }
        }
        return bestP;
    }

    record StaffInv(ItemStack[] contents, ItemStack[] armor, float exp, int level) {}
}
