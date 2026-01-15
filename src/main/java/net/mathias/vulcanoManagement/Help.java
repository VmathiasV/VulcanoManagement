package net.mathias.vulcanoManagement;

import org.bukkit.command.*;
import org.bukkit.entity.Player;

public class Help implements CommandExecutor {

    private final VulcanoManagementPlugin pl;

    public Help(VulcanoManagementPlugin pl) {
        this.pl = pl;
    }

    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p)) {
            s.sendMessage(pl.pfx() + pl.c("&cNur Spieler."));
            return true;
        }

        int page = 1;
        if (a.length >= 1) {
            try {
                page = Integer.parseInt(a[0]);
            } catch (NumberFormatException ignored) {}
        }
        if (page < 1) page = 1;
        if (page > 3) page = 3;

        p.sendMessage(pl.pfx() + pl.c("&6&lVulcanoManagement Help &7(&e" + page + "&7/&e3&7)"));

        switch (page) {
            case 1 -> sendPage1(p);
            case 2 -> sendPage2(p);
            case 3 -> sendPage3(p);
        }

        p.sendMessage(pl.pfx() + pl.c("&7Nutze &e/vlmhelp 1-3 &7für weitere Seiten."));
        return true;
    }

    private void sendPage1(Player p) {
        p.sendMessage(pl.pfx() + pl.c("&ePunishment"));
        p.sendMessage(pl.pfx() + pl.c("&7/ban NAME DAUER GRUND"));
        p.sendMessage(pl.pfx() + pl.c("&7/tempban NAME DAUER GRUND"));
        p.sendMessage(pl.pfx() + pl.c("&7/unban NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/banlist"));
        p.sendMessage(pl.pfx() + pl.c("&7/mute NAME DAUER GRUND"));
        p.sendMessage(pl.pfx() + pl.c("&7/unmute NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/muteinfo NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/kick NAME GRUND"));
        p.sendMessage(pl.pfx() + pl.c("&7/punish NAME &8(GUI)"));

        p.sendMessage(pl.pfx() + pl.c("&eDauer-Formate"));
        p.sendMessage(pl.pfx() + pl.c("&71d 2h 10m 30s, auch kombinierbar: 1d2h"));
        p.sendMessage(pl.pfx() + pl.c("&7perm = permanent"));
    }

    private void sendPage2(Player p) {
        p.sendMessage(pl.pfx() + pl.c("&eModeration"));
        p.sendMessage(pl.pfx() + pl.c("&7/history NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/warn NAME GRUND"));
        p.sendMessage(pl.pfx() + pl.c("&7/freeze NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/clearchat"));
        p.sendMessage(pl.pfx() + pl.c("&7/seen NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/check NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/note NAME TEXT"));
        p.sendMessage(pl.pfx() + pl.c("&7/notes NAME [page]"));

        p.sendMessage(pl.pfx() + pl.c("&eReports"));
        p.sendMessage(pl.pfx() + pl.c("&7/report NAME GRUND"));
        p.sendMessage(pl.pfx() + pl.c("&7/reports &8(Liste + GUI)"));
        p.sendMessage(pl.pfx() + pl.c("&7/reports open|closed|all"));

        p.sendMessage(pl.pfx() + pl.c("&eJail"));
        p.sendMessage(pl.pfx() + pl.c("&7/jail NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/unjail NAME"));
    }

    private void sendPage3(Player p) {
        p.sendMessage(pl.pfx() + pl.c("&eStaff Tools"));
        p.sendMessage(pl.pfx() + pl.c("&7/staffmode"));
        p.sendMessage(pl.pfx() + pl.c("&7/stafflist"));
        p.sendMessage(pl.pfx() + pl.c("&7/invsee NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/endersee NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/tp NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/tphere NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/xraycheck NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/alts NAME"));
        p.sendMessage(pl.pfx() + pl.c("&7/illegalscan NAME"));
        p.sendMessage(pl.pfx() + pl.c("&eUtility"));
        p.sendMessage(pl.pfx() + pl.c("&7/gm 0/1/2/3"));
        p.sendMessage(pl.pfx() + pl.c("&7/fly"));
        p.sendMessage(pl.pfx() + pl.c("&7/v &8(Vanish)"));
        p.sendMessage(pl.pfx() + pl.c("&7/staffchat [MSG] &8(/sc)"));
        p.sendMessage(pl.pfx() + pl.c("&7/slowchat <sekunden|off>"));
        p.sendMessage(pl.pfx() + pl.c("&7/wartungen <an|aus|add|info>"));
    }
}
