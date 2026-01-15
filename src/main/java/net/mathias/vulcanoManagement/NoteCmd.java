package net.mathias.vulcanoManagement;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;

import java.util.Arrays;

public class NoteCmd implements CommandExecutor {

    private final VulcanoManagementPlugin pl;

    public NoteCmd(VulcanoManagementPlugin pl) {
        this.pl = pl;
    }

    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!pl.perm(s, "vulcano.note")) return true;
        if (a.length < 2) {
            s.sendMessage(pl.pfx() + pl.c("&cUsage: /note NAME TEXT"));
            return true;
        }

        OfflinePlayer t = Bukkit.getOfflinePlayer(a[0]);
        if (t.getName() == null) {
            s.sendMessage(pl.pfx() + pl.c("&cSpieler nicht gefunden."));
            return true;
        }

        String text = String.join(" ", Arrays.copyOfRange(a, 1, a.length));
        pl.notes().addNote(t.getUniqueId(), s.getName(), text);

        s.sendMessage(pl.pfx() + pl.c("&aNote hinzugefügt für &f" + t.getName()));
        return true;
    }
}
