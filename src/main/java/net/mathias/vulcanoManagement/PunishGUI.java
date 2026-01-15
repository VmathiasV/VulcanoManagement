package net.mathias.vulcanoManagement;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Map;
import java.util.UUID;

public class PunishGUI {

    public record Pending(UUID target, Type type) {}
    public enum Type { BAN, MUTE, KICK, UNMUTE }

    private final VulcanoManagementPlugin pl;

    public PunishGUI(VulcanoManagementPlugin pl) {
        this.pl = pl;
    }

    public void open(Player staff, Player target) {
        Inventory inv = Bukkit.createInventory(null, 9, pl.c("&6Punish: &f" + target.getName()));

        inv.setItem(1, item(Material.RED_CONCRETE, "&cBan"));
        inv.setItem(3, item(Material.ORANGE_CONCRETE, "&6Kick"));
        inv.setItem(5, item(Material.YELLOW_CONCRETE, "&eMute"));
        inv.setItem(7, item(Material.LIME_CONCRETE, "&aUnmute"));

        staff.openInventory(inv);
        staff.sendMessage(pl.pfx() + pl.c("&7Wähle eine Aktion."));
    }

    private ItemStack item(Material m, String name) {
        ItemStack it = new ItemStack(m);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(pl.c(name));
        it.setItemMeta(im);
        return it;
    }

    public void handleClick(InventoryClickEvent e, Map<UUID, Pending> pendingMap) {
        if (!(e.getWhoClicked() instanceof Player staff)) return;
        if (e.getView().getTitle() == null) return;
        if (!e.getView().getTitle().contains("Punish:")) return;

        e.setCancelled(true);
        ItemStack it = e.getCurrentItem();
        if (it == null) return;

        String title = e.getView().getTitle();
        String targetName = pl.c(title).replace("Punish: ", "").trim();
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            staff.closeInventory();
            staff.sendMessage(pl.pfx() + pl.c("&cSpieler nicht mehr online."));
            return;
        }

        Type type = switch (it.getType()) {
            case RED_CONCRETE -> Type.BAN;
            case ORANGE_CONCRETE -> Type.KICK;
            case YELLOW_CONCRETE -> Type.MUTE;
            case LIME_CONCRETE -> Type.UNMUTE;
            default -> null;
        };
        if (type == null) return;

        staff.closeInventory();

        if (type == Type.UNMUTE) {
            Bukkit.dispatchCommand(staff, "unmute " + target.getName());
            return;
        }
        if (type == Type.KICK) {
            staff.sendMessage(pl.pfx() + pl.c("&7Schreib jetzt im Chat den Kick-Grund."));
        } else {
            staff.sendMessage(pl.pfx() + pl.c("&7Schreib jetzt im Chat: &eDAUER GRUND"));
            staff.sendMessage(pl.pfx() + pl.c("&7Beispiel: &f10m Spam &7(oder nur Grund = perm bei Ban)"));
        }

        pendingMap.put(staff.getUniqueId(), new Pending(target.getUniqueId(), type));
    }

    public void applyPending(Player staff, Pending pen, String chatInput) {
        Player target = Bukkit.getPlayer(pen.target());
        if (target == null) {
            staff.sendMessage(pl.pfx() + pl.c("&cSpieler offline."));
            return;
        }

        switch (pen.type()) {
            case KICK -> Bukkit.dispatchCommand(staff, "kick " + target.getName() + " " + chatInput);
            case MUTE, BAN -> {
                String[] split = chatInput.split(" ");
                if (split.length >= 2 && Dur.parse(split[0]) != Long.MIN_VALUE) {
                    String dur = split[0];
                    String reason = chatInput.substring(dur.length()).trim();
                    Bukkit.dispatchCommand(staff, pen.type() == Type.BAN
                            ? "ban " + target.getName() + " " + dur + " " + reason
                            : "mute " + target.getName() + " " + dur + " " + reason);
                } else {
                    if (pen.type() == Type.BAN) {
                        Bukkit.dispatchCommand(staff, "ban " + target.getName() + " " + chatInput);
                    } else {
                        staff.sendMessage(pl.pfx() + pl.c("&cMute braucht Dauer. Beispiel: 10m Grund"));
                    }
                }
            }
            default -> {}
        }
    }
}
