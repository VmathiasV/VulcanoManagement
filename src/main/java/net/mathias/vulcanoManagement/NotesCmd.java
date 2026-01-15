package net.mathias.vulcanoManagement;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class NotesCmd implements CommandExecutor {

    private final VulcanoManagementPlugin pl;

    public NotesCmd(VulcanoManagementPlugin pl) {
        this.pl = pl;
    }

    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!pl.perm(s, "vulcano.notes")) return true;
        if (a.length < 1) {
            s.sendMessage(pl.pfx() + pl.c("&cUsage: /notes NAME [page]"));
            return true;
        }

        OfflinePlayer t = Bukkit.getOfflinePlayer(a[0]);
        if (t.getName() == null) {
            s.sendMessage(pl.pfx() + pl.c("&cSpieler nicht gefunden."));
            return true;
        }

        int page = 1;
        if (a.length >= 2) {
            try { page = Math.max(1, Integer.parseInt(a[1])); } catch (NumberFormatException ignored) {}
        }

        List<NoteManager.Note> list = pl.notes().getNotes(t.getUniqueId());
        if (list.isEmpty()) {
            s.sendMessage(pl.pfx() + pl.c("&7Keine Notes für &f" + t.getName()));
            return true;
        }

        int perPage = 8;
        int maxPage = (int) Math.ceil(list.size() / (double) perPage);
        if (page > maxPage) page = maxPage;

        s.sendMessage(pl.pfx() + pl.c("&eNotes für &f" + t.getName() + " &7(&e" + page + "&7/&e" + maxPage + "&7)"));

        SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        int start = (page - 1) * perPage;
        int end = Math.min(start + perPage, list.size());

        for (int i = start; i < end; i++) {
            var n = list.get(i);
            String time = df.format(new Date(n.time()));
            s.sendMessage(pl.c("&7- &f" + n.text() + " &8| &7von &e" + n.by() + " &8| &7" + time));
        }

        if (maxPage > 1)
            s.sendMessage(pl.pfx() + pl.c("&7Nutze &e/notes " + t.getName() + " <page>"));

        return true;
    }
}
