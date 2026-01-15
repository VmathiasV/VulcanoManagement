package net.mathias.vulcanoManagement;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class WartungenCommand implements CommandExecutor, TabCompleter {

    private final VulcanoManagementPlugin plugin;
    private final MaintenanceManager mm;

    public WartungenCommand(VulcanoManagementPlugin plugin, MaintenanceManager mm) {
        this.plugin = plugin;
        this.mm = mm;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Nur Ingame-Spieler.");
            return true;
        }

        if (!p.hasPermission("vulcanomanagement.wartungen")) {
            p.sendMessage(plugin.pfx() + plugin.c("§cKeine Rechte."));
            return true;
        }

        if (args.length == 0) {
            sendHelp(p);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "an":
                if (mm.isEnabled()) {
                    p.sendMessage(plugin.pfx() + plugin.c("§7Wartungsmodus ist bereits §aaktiv§7."));
                    return true;
                }
                mm.setEnabled(true);
                p.sendMessage(plugin.pfx() + plugin.c("§aWartungsmodus aktiviert."));
                return true;

            case "aus":
                if (!mm.isEnabled()) {
                    p.sendMessage(plugin.pfx() + plugin.c("§7Wartungsmodus ist bereits §cdeaktiviert§7."));
                    return true;
                }
                mm.setEnabled(false);
                p.sendMessage(plugin.pfx() + plugin.c("§cWartungsmodus deaktiviert."));
                return true;

            case "add":
                if (args.length < 2) {
                    p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen add line <Text>"));
                    p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen add user <Name>"));
                    return true;
                }

                if (args[1].equalsIgnoreCase("user")) {
                    if (args.length < 3) {
                        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen add user <Name>"));
                        return true;
                    }
                    OfflinePlayer off = Bukkit.getOfflinePlayer(args[2]);
                    if (off.getName() == null) {
                        p.sendMessage(plugin.pfx() + plugin.c("§cDieser Spieler war noch nie auf dem Server."));
                        return true;
                    }
                    mm.addAllowed(off.getUniqueId());
                    p.sendMessage(plugin.pfx() + plugin.c("§a" + off.getName() + " darf nun auch während Wartungen joinen."));
                    return true;
                }

                if (args[1].equalsIgnoreCase("line")) {
                    if (args.length < 3) {
                        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen add line <Text>"));
                        return true;
                    }
                    String line = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length));
                    mm.addLine(line);
                    p.sendMessage(plugin.pfx() + plugin.c("§aZeile zur Wartungsnachricht hinzugefügt."));
                    return true;
                }

                String line = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                mm.addLine(line);
                p.sendMessage(plugin.pfx() + plugin.c("§aZeile zur Wartungsnachricht hinzugefügt."));
                return true;

            case "remove":
                if (args.length < 2) {
                    p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen remove user <Name>"));
                    p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen remove line <Nummer>"));
                    return true;
                }

                if (args[1].equalsIgnoreCase("user")) {
                    if (args.length < 3) {
                        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen remove user <Name>"));
                        return true;
                    }
                    OfflinePlayer off = Bukkit.getOfflinePlayer(args[2]);
                    if (off.getName() == null) {
                        p.sendMessage(plugin.pfx() + plugin.c("§cSpieler nicht gefunden."));
                        return true;
                    }
                    mm.removeAllowed(off.getUniqueId());
                    p.sendMessage(plugin.pfx() + plugin.c("§c" + off.getName() + " wurde von der Wartungs-Whitelist entfernt."));
                    return true;
                }

                if (args[1].equalsIgnoreCase("line")) {
                    if (args.length < 3) {
                        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen remove line <Nummer>"));
                        return true;
                    }
                    int index;
                    try {
                        index = Integer.parseInt(args[2]) - 1;
                    } catch (NumberFormatException ex) {
                        p.sendMessage(plugin.pfx() + plugin.c("§cBitte gib eine gültige Zahl an."));
                        return true;
                    }
                    if (mm.removeLine(index)) {
                        p.sendMessage(plugin.pfx() + plugin.c("§aZeile " + (index + 1) + " wurde entfernt."));
                    } else {
                        p.sendMessage(plugin.pfx() + plugin.c("§cUngültige Zeilennummer."));
                    }
                    return true;
                }

                sendHelp(p);
                return true;

            case "info":
                p.sendMessage(plugin.pfx() + plugin.c("§eWartungsmodus: " + (mm.isEnabled() ? "§aAN" : "§cAUS")));

                p.sendMessage(plugin.pfx() + plugin.c("§eSpieler mit Zugang während Wartungen:"));
                List<java.util.UUID> allowed = mm.getAllowedPlayers();
                if (allowed.isEmpty()) {
                    p.sendMessage("§8» §7Keine Spieler eingetragen.");
                } else {
                    for (java.util.UUID id : allowed) {
                        OfflinePlayer off = Bukkit.getOfflinePlayer(id);
                        String name = off.getName() != null ? off.getName() : id.toString().substring(0, 8);
                        p.sendMessage("§8» §f" + name);
                    }
                }

                p.sendMessage("§7Aktuelle Wartungsnachricht:");
                int i = 1;
                for (String l : mm.getLines()) {
                    p.sendMessage("§8" + (i++) + ". §r" + plugin.c(l));
                }
                return true;

            default:
                sendHelp(p);
                return true;
        }
    }

    private void sendHelp(Player p) {
        p.sendMessage(plugin.pfx() + plugin.c("§eWartungen-Befehle:"));
        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen an - §fWartungsmodus aktivieren"));
        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen aus - §fWartungsmodus deaktivieren"));
        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen add line <Text> - §fZeile zur Nachricht hinzufügen"));
        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen add user <Name> - §fSpieler zur Wartungs-Whitelist"));
        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen remove user <Name> - §fSpieler entfernen"));
        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen remove line <Nummer> - Zeile entfernen"));
        p.sendMessage(plugin.pfx() + plugin.c("§7/wartungen info - Status & aktuelle Nachricht anzeigen"));
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> list = new ArrayList<>();

        if (a.length == 1) {
            list.add("an");
            list.add("aus");
            list.add("add");
            list.add("remove");
            list.add("info");
            return list;
        }

        if (a.length == 2) {
            if (a[0].equalsIgnoreCase("add") || a[0].equalsIgnoreCase("remove")) {
                list.add("user");
                list.add("line");
                return list;
            }
        }

        if (a.length == 3) {
            if ((a[0].equalsIgnoreCase("add") || a[0].equalsIgnoreCase("remove"))
                    && a[1].equalsIgnoreCase("user")) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    list.add(p.getName());
                }
                return list;
            }

            if (a[0].equalsIgnoreCase("remove") && a[1].equalsIgnoreCase("line")) {
                int size = mm.getLines().size();
                for (int i = 1; i <= size; i++) {
                    list.add(String.valueOf(i));
                }
                return list;
            }
        }

        return list;
    }
}
