package net.mathias.vulcanoManagement;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;

public class ReportsGUI {

    private final VulcanoManagementPlugin pl;
    private final ReportManager rm;

    private final Map<UUID, ReportManager.Status> openFilter = new HashMap<>();
    private final Map<UUID, String> selectedReport = new HashMap<>();

    public ReportsGUI(VulcanoManagementPlugin pl, ReportManager rm) {
        this.pl = pl;
        this.rm = rm;
    }

    public void open(Player p, ReportManager.Status filter) {
        openFilter.put(p.getUniqueId(), filter);
        Inventory inv = Bukkit.createInventory(null, 54, pl.c("&6Reports"));

        List<ReportManager.Report> list = rm.getReports(filter);

        int slot = 0;
        for (ReportManager.Report r : list) {
            if (slot >= 45) break;

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta sm = (SkullMeta) head.getItemMeta();
            sm.setOwningPlayer(Bukkit.getOfflinePlayer(r.target()));
            sm.setDisplayName(pl.c("&e" + rm.name(r.target())));

            List<String> lore = new ArrayList<>();
            lore.add(pl.c("&7ID: &f" + r.id()));
            lore.add(pl.c("&7Reporter: &f" + rm.name(r.reporter())));
            lore.add(pl.c("&7Status: &f" + r.status().name()));
            lore.add(pl.c("&7Grund: &f" + r.reason()));
            lore.add(pl.c("&8Klick -> Optionen"));

            sm.setLore(lore);
            head.setItemMeta(sm);

            inv.setItem(slot++, head);
        }

        inv.setItem(45, item(Material.LIME_DYE, "&aOPEN", "&7Filter: nur offene"));
        inv.setItem(46, item(Material.GRAY_DYE, "&7CLOSED", "&7Filter: nur closed"));
        inv.setItem(47, item(Material.BOOK, "&eALL", "&7Filter: alles"));
        inv.setItem(53, item(Material.BARRIER, "&cSchließen", "&7GUI schließen"));

        p.openInventory(inv);
    }

    private Inventory options(Player p, ReportManager.Report r) {
        Inventory inv = Bukkit.createInventory(null, 27, pl.c("&6Report Optionen"));

        inv.setItem(11, item(Material.ENDER_PEARL, "&aZum Ziel teleportieren", "&7TP zu " + rm.name(r.target())));
        inv.setItem(12, item(Material.COMPASS, "&eZum Reporter teleportieren", "&7TP zu " + rm.name(r.reporter())));
        inv.setItem(13, item(Material.ENDER_EYE, "&bSpectate Ziel", "&7Spectator auf " + rm.name(r.target())));

        inv.setItem(15, item(Material.LIME_CONCRETE, "&aReport schließen", "&7Status -> CLOSED"));
        inv.setItem(16, item(Material.RED_CONCRETE, "&cReport löschen", "&7Permanent entfernen"));

        inv.setItem(22, item(Material.ARROW, "&7Zurück", "&7Zur Reportliste"));

        return inv;
    }

    private ItemStack item(Material m, String name, String lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(pl.c(name));
        im.setLore(Collections.singletonList(pl.c(lore)));
        it.setItemMeta(im);
        return it;
    }

    public void handleClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getCurrentItem() == null) return;

        String title = e.getView().getTitle();
        if (!ChatColor.stripColor(title).equalsIgnoreCase("Reports")
                && !ChatColor.stripColor(title).equalsIgnoreCase("Report Optionen")) return;

        e.setCancelled(true);

        ItemStack it = e.getCurrentItem();
        Material m = it.getType();

        if (ChatColor.stripColor(title).equalsIgnoreCase("Reports")) {
            if (m == Material.BARRIER) {
                p.closeInventory();
                return;
            }
            if (m == Material.LIME_DYE) {
                open(p, ReportManager.Status.OPEN);
                return;
            }
            if (m == Material.GRAY_DYE) {
                open(p, ReportManager.Status.CLOSED);
                return;
            }
            if (m == Material.BOOK) {
                open(p, null);
                return;
            }

            if (m == Material.PLAYER_HEAD) {
                ItemMeta meta = it.getItemMeta();
                if (meta == null || meta.getLore() == null) return;

                String idLine = ChatColor.stripColor(meta.getLore().get(0));
                String id = idLine.replace("ID:", "").trim();
                ReportManager.Report r = rm.getById(id);
                if (r == null) return;

                selectedReport.put(p.getUniqueId(), id);
                p.openInventory(options(p, r));
            }
            return;
        }

        if (ChatColor.stripColor(title).equalsIgnoreCase("Report Optionen")) {
            String id = selectedReport.get(p.getUniqueId());
            if (id == null) {
                open(p, openFilter.getOrDefault(p.getUniqueId(), ReportManager.Status.OPEN));
                return;
            }
            ReportManager.Report r = rm.getById(id);
            if (r == null) {
                open(p, openFilter.getOrDefault(p.getUniqueId(), ReportManager.Status.OPEN));
                return;
            }

            if (m == Material.ARROW) {
                open(p, openFilter.getOrDefault(p.getUniqueId(), ReportManager.Status.OPEN));
                return;
            }

            if (m == Material.ENDER_PEARL) {
                Player t = Bukkit.getPlayer(r.target());
                if (t != null) {
                    p.teleport(t.getLocation());
                    p.sendMessage(pl.pfx() + pl.c("&aTeleportiert zu &f" + t.getName()));
                } else {
                    p.sendMessage(pl.pfx() + pl.c("&cZiel ist nicht online."));
                }
                return;
            }

            if (m == Material.COMPASS) {
                Player rep = Bukkit.getPlayer(r.reporter());
                if (rep != null) {
                    p.teleport(rep.getLocation());
                    p.sendMessage(pl.pfx() + pl.c("&aTeleportiert zu &f" + rep.getName()));
                } else {
                    p.sendMessage(pl.pfx() + pl.c("&cReporter ist nicht online."));
                }
                return;
            }

            if (m == Material.ENDER_EYE) {
                Player t = Bukkit.getPlayer(r.target());
                if (t != null) {
                    p.setGameMode(GameMode.SPECTATOR);
                    p.teleport(t.getLocation());
                    p.sendMessage(pl.pfx() + pl.c("&bSpectate auf &f" + t.getName()));
                } else {
                    p.sendMessage(pl.pfx() + pl.c("&cZiel ist nicht online."));
                }
                return;
            }

            if (m == Material.LIME_CONCRETE) {
                if (!p.hasPermission("vulcano.reports.close")) {
                    p.sendMessage(pl.pfx() + pl.c("&cKeine Rechte."));
                    return;
                }
                rm.setStatus(id, ReportManager.Status.CLOSED);
                pl.history().add(r.target(), "REPORT_CLOSED", p.getName(), 0, r.reason());
                p.sendMessage(pl.pfx() + pl.c("&aReport geschlossen."));
                open(p, openFilter.getOrDefault(p.getUniqueId(), ReportManager.Status.OPEN));
                return;
            }

            if (m == Material.RED_CONCRETE) {
                if (!p.hasPermission("vulcano.reports.delete")) {
                    p.sendMessage(pl.pfx() + pl.c("&cKeine Rechte."));
                    return;
                }
                rm.delete(id);
                pl.history().add(r.target(), "REPORT_DELETED", p.getName(), 0, r.reason());
                p.sendMessage(pl.pfx() + pl.c("&cReport gelöscht."));
                open(p, openFilter.getOrDefault(p.getUniqueId(), ReportManager.Status.OPEN));
            }
        }
    }
}
