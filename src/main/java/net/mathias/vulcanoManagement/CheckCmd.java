package net.mathias.vulcanoManagement;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class CheckCmd implements CommandExecutor {

    private final VulcanoManagementPlugin pl;

    public CheckCmd(VulcanoManagementPlugin pl) {
        this.pl = pl;
    }

    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!pl.perm(s, "vulcano.check")) return true;
        if (a.length < 1) {
            s.sendMessage(pl.pfx() + pl.c("&cUsage: /check NAME"));
            return true;
        }

        OfflinePlayer t = Bukkit.getOfflinePlayer(a[0]);
        if (t.getName() == null) {
            s.sendMessage(pl.pfx() + pl.c("&cSpieler nicht gefunden."));
            return true;
        }

        s.sendMessage(pl.pfx() + pl.c("&6Check: &f" + t.getName()));
        s.sendMessage(pl.pfx() + pl.c("&7Online: &f" + (t.isOnline() ? "ja" : "nein")));

        List<NoteManager.Note> notes = pl.notes().getNotes(t.getUniqueId());
        if (notes.isEmpty()) {
            s.sendMessage(pl.pfx() + pl.c("&7Notes: &fkeine"));
            return true;
        }

        SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        s.sendMessage(pl.pfx() + pl.c("&eNotes (&f" + notes.size() + "&e):"));

        int shown = 0;
        for (var n : notes) {
            if (shown++ >= 5) break;
            String time = df.format(new Date(n.time()));
            s.sendMessage(pl.c("&7- &f" + n.text() + " &8| &7von &e" + n.by() + " &8| &7" + time));
        }

        return true;
    }
}
