package net.mathias.vulcanoManagement;

import org.bukkit.BanEntry;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class VulcanoManagementPlugin extends JavaPlugin implements Listener {

    private PunishManager pm;
    private HistoryManager hm;
    private WarnManager wm;
    private SeenManager sm;
    private DiscordLogger dl;
    private ReportManager rm;
    private JailManager jm;
    private StaffModeManager stm;
    private AltManager am;
    private CombatManager cm;
    private NoteManager nm;

    private PunishGUI punishGui;
    private ReportsGUI reportsGui;

    private final Set<UUID> vanished = new HashSet<>();
    private final Set<UUID> staffChatToggle = new HashSet<>();
    private final Set<UUID> frozen = new HashSet<>();
    private final Map<UUID, PunishGUI.Pending> pending = new ConcurrentHashMap<>();

    private int slowchatSec = 0;
    private final Map<UUID, Long> lastChat = new ConcurrentHashMap<>();

    public static String prefix;

    private MaintenanceManager maintenanceManager;


    private NamespacedKey jailKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        prefix = getConfig().getString("prefix", "&7[&6&lVulcano&f&lSMP&7]&r ");

        jailKey = new NamespacedKey(this, "jail_uuid");

        pm = new PunishManager(this);
        hm = new HistoryManager(this);
        wm = new WarnManager(this);
        sm = new SeenManager(this);
        dl = new DiscordLogger(this);
        rm = new ReportManager(this);
        jm = new JailManager(this);
        am = new AltManager(this);
        cm = new CombatManager(this);
        nm = new NoteManager(this);
        maintenanceManager = new MaintenanceManager(this);

        punishGui = new PunishGUI(this);
        reportsGui = new ReportsGUI(this, rm);
        stm = new StaffModeManager(this, vanished);

        Bukkit.getPluginManager().registerEvents(this, this);

        getServer().getPluginManager().registerEvents(new MaintenanceListener(maintenanceManager), this);

        reg("mute", new MuteCmd());
        reg("unmute", new UnmuteCmd());
        reg("muteinfo", new MuteInfoCmd());

        reg("ban", new BanCmd());
        reg("unban", new UnbanCmd());
        reg("banlist", new BanListCmd());

        reg("kick", new KickCmd());

        reg("history", new HistoryCmd());
        reg("warn", new WarnCmd());

        reg("freeze", new FreezeCmd());

        reg("gm", new GmCmd());
        reg("fly", new FlyCmd());
        reg("v", new VanishCmd());

        reg("staffchat", new StaffChatCmd());
        reg("sc", new StaffChatCmd());

        reg("clearchat", new ClearChatCmd());
        reg("seen", new SeenCmd());

        reg("invsee", new InvSeeCmd());
        reg("endersee", new EnderSeeCmd());

        reg("tp", new TpCmd());
        reg("tphere", new TpHereCmd());

        reg("report", new ReportCmd());
        reg("reports", new ReportsCmd());

        reg("jail", new JailCmd());
        reg("unjail", new UnjailCmd());

        reg("staffmode", new StaffModeCmd());

        reg("punish", new PunishCmd());

        reg("stafflist", new StaffListCmd());
        reg("xraycheck", new XrayCheckCmd());
        reg("alts", new AltsCmd());
        reg("slowchat", new SlowChatCmd());

        reg("note", new NoteCmd(this));
        reg("notes", new NotesCmd(this));
        reg("check", new CheckCmd(this));
        reg("illegalscan", new IllegalScanCmd(this));
        reg("vlmhelp", new Help(this));

        WartungenCommand wartungenCmd = new WartungenCommand(this, maintenanceManager);
        if (getCommand("wartungen") != null) {
            getCommand("wartungen").setExecutor(wartungenCmd);
            getCommand("wartungen").setTabCompleter(wartungenCmd);
        } else {
            getLogger().warning("Command 'wartungen' ist nicht in der plugin.yml registriert!");
        }

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!getConfig().getBoolean("combatlog.enabled", true)) return;
            for (Player p : Bukkit.getOnlinePlayers()) {
                UUID id = p.getUniqueId();
                if (!cm.inCombat(id)) continue;
                long left = cm.left(id) / 1000L;
                sendActionBar(p, "&c⚔ Im Kampf: &e" + left + "s");
            }
        }, 20L, 20L);

        getLogger().info("VulcanoManagement enabled.");
    }


    @Override
    public void onDisable() {
        pm.save();
        hm.save();
        wm.save();
        sm.save();
        rm.save();
        jm.save();
        am.save();
        nm.save();
        getLogger().info("VulcanoManagement disabled.");
    }

    private void reg(String cmd, CommandExecutor ex) {
        Objects.requireNonNull(getCommand(cmd)).setExecutor(ex);
    }

    public String c(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public String pfx() {
        return c(prefix);
    }

    public boolean perm(CommandSender s, String p) {
        if (s.hasPermission(p) || s.isOp()) return true;
        s.sendMessage(pfx() + c("&cKeine Rechte."));
        return false;
    }

    private boolean bypass(OfflinePlayer t, String bypassPerm) {
        Player tp = Bukkit.getPlayer(t.getUniqueId());
        return tp != null && tp.hasPermission(bypassPerm);
    }

    private OfflinePlayer off(String name) {
        return Bukkit.getOfflinePlayer(name);
    }

    public NoteManager notes() {
        return nm;
    }

    public HistoryManager history() {
        return hm;
    }

    private void sendActionBar(Player p, String msg) {
        String m = pfx() + c(msg);
        try {
            p.sendActionBar(m);
        } catch (Throwable t) {
            try {
                p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                        new net.md_5.bungee.api.chat.TextComponent(m));
            } catch (Throwable ignored) {
            }
        }
    }


    private String estimateObsiTime(int blocks) {
        double seconds = blocks * 2.0;
        int min = (int) (seconds / 60);
        int sec = (int) Math.round(seconds - min * 60);
        if (min <= 0) return sec + "s";
        return min + "m " + sec + "s";
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncPlayerChatEvent e) {
        UUID id = e.getPlayer().getUniqueId();

        if (pending.containsKey(id)) {
            PunishGUI.Pending pen = pending.remove(id);
            e.setCancelled(true);
            String msg = e.getMessage();
            Bukkit.getScheduler().runTask(this, () -> punishGui.applyPending(e.getPlayer(), pen, msg));
            return;
        }

        if (frozen.contains(id)) {
            e.getPlayer().sendMessage(pfx() + c("&cDu bist gefreezed."));
            e.setCancelled(true);
            return;
        }

        if (staffChatToggle.contains(id)) {
            e.setCancelled(true);
            sendStaffChat(e.getPlayer(), e.getMessage());
            return;
        }

        if (slowchatSec > 0 && !e.getPlayer().hasPermission("vulcano.slowchat.bypass")) {
            long now = System.currentTimeMillis();
            long last = lastChat.getOrDefault(id, 0L);
            long diff = now - last;
            if (diff < slowchatSec * 1000L) {
                long left = (slowchatSec * 1000L - diff) / 1000L;
                e.getPlayer().sendMessage(pfx() + c("&cSlowchat aktiv. Warte noch &e" + left + "s"));
                e.setCancelled(true);
                return;
            }
            lastChat.put(id, now);
        }

        if (pm.isMuted(id)) {
            long left = pm.left(id);
            String t = left < 0 ? "permanent" : Dur.fmt(left);
            e.getPlayer().sendMessage(pfx() + c("&cDu bist gemutet. Rest: &e" + t));
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        sm.updateJoin(e.getPlayer());

        if (pm.isMuted(id) && pm.left(id) == 0) pm.unmute(id);

        for (UUID v : vanished) {
            Player vp = Bukkit.getPlayer(v);
            if (vp != null) e.getPlayer().hidePlayer(this, vp);
        }

        if (jm.isJailed(id)) {
            e.getPlayer().teleport(jm.getJailLocation());
            e.getPlayer().sendMessage(pfx() + c("&cDu bist im Jail."));
        }

        am.onJoinCheck(e.getPlayer(), this::alertStaffAlt);
    }

    private void alertStaffAlt(String line) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("vulcano.altalert")) p.sendMessage(pfx() + c(line));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        sm.updateQuit(e.getPlayer());

        if (!getConfig().getBoolean("combatlog.enabled", true)) return;

        Player p = e.getPlayer();
        UUID id = p.getUniqueId();
        if (p.hasPermission("vulcano.combatlog.bypass")) return;

        if (cm.inCombat(id)) {
            String punish = getConfig().getString("combatlog.punishment", "kill");

            if ("tempban".equalsIgnoreCase(punish)) {
                long dur = Dur.parse(getConfig().getString("combatlog.tempban-duration", "5m"));
                Date exp = dur < 0 ? null : new Date(System.currentTimeMillis() + dur);
                Bukkit.getBanList(BanList.Type.NAME).addBan(p.getName(), "Combat Logging", exp, "CombatLog");

                hm.add(id, "COMBATLOG_BAN", "CombatLog", dur, "Combat Logging");
                dl.log("COMBATLOG_BAN", p.getName(), "CombatLog", Dur.fmt(dur), "Combat Logging");
            } else {
                p.setHealth(0.0);
                hm.add(id, "COMBATLOG_KILL", "CombatLog", 0, "Combat Logging");
                dl.log("COMBATLOG_KILL", p.getName(), "CombatLog", "-", "Combat Logging");
            }

            Bukkit.broadcastMessage(pfx() + c("&c" + p.getName() + " hat im Kampf ausgeloggt!"));
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        UUID id = e.getPlayer().getUniqueId();

        if (frozen.contains(id)) {
            if (e.getFrom().distanceSquared(e.getTo()) > 0) {
                e.setTo(e.getFrom());
            }
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        UUID id = p.getUniqueId();


        if (jm.hasTask(id)) {

            if (e.getBlock().getType() != Material.OBSIDIAN
                    || !jm.isObsidianBlock(e.getBlock().getLocation())) {
                e.setCancelled(true);
                p.sendMessage(pfx() + c("&cIm Jail darfst du nur das Obsidian der Strafe abbauen."));
                return;
            }

            ItemStack hand = p.getInventory().getItemInMainHand();
            if (hand == null || hand.getType() != Material.GOLDEN_PICKAXE) {
                e.setCancelled(true);
                p.sendMessage(pfx() + c("&cDu musst die Jail-Goldspitzhacke mit Effizienz III benutzen."));
                return;
            }
            if (!hand.containsEnchantment(Enchantment.EFFICIENCY)
                    || hand.getEnchantmentLevel(Enchantment.EFFICIENCY) < 3) {
                e.setCancelled(true);
                p.sendMessage(pfx() + c("&cDie Goldspitzhacke muss Effizienz III haben."));
                return;
            }

            Location loc = e.getBlock().getLocation();

            int done = jm.incrementTask(id);
            JailManager.ObsiTask task = jm.getTask(id);
            int req = task == null ? 0 : task.required;

            p.sendMessage(pfx() + c("&7Obsidian abgebaut: &e" + done + "&7/&e" + req));
            sendActionBar(p, "&7Obsi-Fortschritt: &e" + done + "&7/&e" + req);

            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (loc.getWorld() != null && loc.getBlock().getType() == Material.AIR) {
                    loc.getBlock().setType(Material.OBSIDIAN);
                }
            }, 5L);

            if (task != null && done >= task.required) {
                jm.clearTask(id);
                jm.unjail(id);
                jm.restorePlayerState(p);
                p.sendMessage(pfx() + c("&aDu hast deine Obsidian-Strafe erfüllt und bist frei."));
                sendActionBar(p, "&aStrafe erledigt!");
            }

            return;
        }

        if (frozen.contains(id) || jm.isJailed(id)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (frozen.contains(e.getPlayer().getUniqueId()) || jm.isJailed(e.getPlayer().getUniqueId()))
            e.setCancelled(true);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (jm.isJailed(e.getPlayer().getUniqueId())) {
            e.setCancelled(true);
            return;
        }
        stm.handleToolUse(e, e.getPlayer());
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player p) {
            if (frozen.contains(p.getUniqueId()) || jm.isJailed(p.getUniqueId())) e.setCancelled(true);
            if (getConfig().getBoolean("combatlog.enabled", true) && !p.hasPermission("vulcano.combatlog.bypass"))
                cm.tag(p);
        }
        if (e.getEntity() instanceof Player v) {
            if (getConfig().getBoolean("combatlog.enabled", true) && !v.hasPermission("vulcano.combatlog.bypass"))
                cm.tag(v);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAnyDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (!getConfig().getBoolean("combatlog.enabled", true)) return;
        if (p.hasPermission("vulcano.combatlog.bypass")) return;
        if (e.getFinalDamage() <= 0) return;
        cm.tag(p);
    }

    @EventHandler
    public void invEdit(InventoryClickEvent e) {
        if (e.getWhoClicked() instanceof Player p &&
                (frozen.contains(p.getUniqueId()) || jm.isJailed(p.getUniqueId()))) {
            e.setCancelled(true);
        }

        punishGui.handleClick(e, pending);
        reportsGui.handleClick(e);
        handleJailGuiClick(e);
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        String base = e.getMessage().toLowerCase(Locale.ROOT).split(" ")[0].replace("/", "");

        if (jm.isJailed(p.getUniqueId())) {
            if (!jm.isAllowed(base)) {
                e.setCancelled(true);
                p.sendMessage(pfx() + c("&cIm Jail sind nur wenige Commands erlaubt."));
            }
            return;
        }

        if (getConfig().getBoolean("combatlog.enabled", true)
                && cm.inCombat(p.getUniqueId())
                && !p.hasPermission("vulcano.combatlog.bypass")) {

            List<String> blocked = getConfig().getStringList("combatlog.blocked-commands");
            if (blocked == null || blocked.isEmpty())
                blocked = Arrays.asList("spawn", "home", "rtp");

            if (blocked.contains(base)) {
                e.setCancelled(true);
                long left = cm.left(p.getUniqueId()) / 1000L;
                p.sendMessage(pfx() + c("&cDu bist im Kampf (&e" + left + "s&c). Command blockiert."));
            }
        }
    }

    private void sendBanHelp(CommandSender s) {
        s.sendMessage(pfx() + c("&e/ban HELP"));
        s.sendMessage(pfx() + c("&7Syntax: &f/ban NAME DAUER GRUND"));
        s.sendMessage(pfx() + c("&7Oder perm: &f/ban NAME [GRUND]"));
        s.sendMessage(pfx() + c("&7Alias: &f/tempban NAME DAUER GRUND"));
        s.sendMessage(pfx() + c("&7Dauer-Formate: 10s, 5m, 2h, 1d, 1w, perm"));
    }

    boolean doBan(CommandSender s, String label, String[] a) {
        if (!perm(s, "vulcano.ban")) return true;

        boolean tempOnly = label.equalsIgnoreCase("tempban");
        if (a.length == 0) {
            s.sendMessage(pfx() + c("&cUsage: /ban NAME DAUER GRUND | /ban NAME [GRUND] | /ban help"));
            return true;
        }

        if (a.length == 1 && a[0].equalsIgnoreCase("help")) {
            sendBanHelp(s);
            return true;
        }

        OfflinePlayer t = off(a[0]);
        if (t.getName() == null) {
            s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
            return true;
        }

        if (bypass(t, "vulcano.ban.bypass")) {
            s.sendMessage(pfx() + c("&cDieser Spieler kann nicht gebannt werden."));
            return true;
        }

        long dur;
        String reason;

        if (a.length == 1) {
            if (tempOnly) {
                s.sendMessage(pfx() + c("&cUsage: /tempban NAME DAUER GRUND"));
                return true;
            }
            dur = -1;
            reason = "Banned.";
        } else {
            long parsed = Dur.parse(a[1]);
            if (parsed == Long.MIN_VALUE) {
                if (tempOnly) {
                    s.sendMessage(pfx() + c("&cUngültige Dauer. Beispiel: 10m, 2h, 1d, 1w"));
                    return true;
                }
                dur = -1;
                reason = String.join(" ", Arrays.copyOfRange(a, 1, a.length));
            } else {
                if (tempOnly && parsed < 0) {
                    s.sendMessage(pfx() + c("&c/tempban ist nur temporär."));
                    return true;
                }
                dur = parsed;
                if (a.length < 3) {
                    s.sendMessage(pfx() + c("&cUsage: /" + label + " NAME DAUER GRUND"));
                    return true;
                }
                reason = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
            }
        }

        Date exp = dur < 0 ? null : new Date(System.currentTimeMillis() + dur);
        Bukkit.getBanList(BanList.Type.NAME).addBan(t.getName(), reason, exp, s.getName());

        String dTxt = dur < 0 ? "permanent" : Dur.fmt(dur);
        s.sendMessage(pfx() + c("&a" + t.getName() + " gebannt für &e" + dTxt + "&a."));

        hm.add(t.getUniqueId(), "BAN", s.getName(), dur, reason);
        dl.log("BAN", t.getName(), s.getName(), dTxt, reason);

        Player tp = Bukkit.getPlayer(t.getUniqueId());
        if (tp != null) {
            tp.kickPlayer(pfx() + c("&cDu wurdest gebannt für &e" + dTxt + "\n&7Grund: &f" + reason));
        }
        return true;
    }

    void sendStaffChat(Player from, String msg) {
        String line = pfx() + c("&b[Staff] &f" + from.getName() + ": &7" + msg);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("vulcano.staffchat.see")) p.sendMessage(line);
        }
    }


    public void openJailList(Player viewer) {
        Set<UUID> jailed = jm.getJailed();
        if (jailed.isEmpty()) {
            viewer.sendMessage(pfx() + c("&7Aktuell ist niemand im Jail."));
            return;
        }

        int count = jailed.size();
        int size = ((count - 1) / 9 + 1) * 9;
        if (size > 54) size = 54;

        Inventory inv = Bukkit.createInventory(
                null,
                size,
                c("&8Jail-Liste &7(&f" + count + "&7)")
        );

        int slot = 0;
        for (UUID id : jailed) {
            if (slot >= size) break;

            OfflinePlayer off = Bukkit.getOfflinePlayer(id);
            String name = off.getName() != null ? off.getName() : id.toString().substring(0, 8);

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                if (off.getName() != null) {
                    meta.setOwningPlayer(off);
                }
                meta.setDisplayName(c("&e" + name));

                JailManager.ObsiTask task = jm.getTask(id);
                List<String> lore = new ArrayList<>();

                boolean online = off.isOnline();
                lore.add(c("&7Status: " + (online ? "&aOnline" : "&cOffline")));
                lore.add(c("&7Jailed: &aJa"));

                if (task != null) {
                    int left = Math.max(0, task.required - task.progress);
                    lore.add(c("&7Obsidian: &e" + task.progress + "&7/&e" + task.required));
                    lore.add(c("&7Rest: &e" + left + " &7Blöcke &8(~" + estimateObsiTime(left) + ")"));
                } else {
                    lore.add(c("&7Obsidian: &cKeine Obsidian-Strafe aktiv"));
                }

                lore.add(" ");
                lore.add(c("&7Linksklick: &fDetails im Chat"));
                lore.add(c("&7Rechtsklick: &cEntjailen"));

                meta.setLore(lore);
                meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

                meta.getPersistentDataContainer().set(
                        jailKey,
                        PersistentDataType.STRING,
                        id.toString()
                );

                head.setItemMeta(meta);
            }

            inv.setItem(slot++, head);
        }

        viewer.openInventory(inv);
    }
    public MaintenanceManager getMaintenanceManager() {
        return maintenanceManager;
    }
    private void unjailFromGui(Player staff, UUID id) {
        OfflinePlayer t = Bukkit.getOfflinePlayer(id);

        jm.unjail(id);
        if (jm.hasTask(id)) {
            jm.clearTask(id);
        }

        /*

        ich setzte das obsidian mit jail setup add aber wenn ich dann mit meinem 2 acc das abbaue steht da immernoch 0/2
        ich setzte das obsidian mit jail setup add aber wenn ich dann mit meinem 2 acc das abbaue steht da immernoch 0/2
        ich setzte das obsidian mit jail setup add aber wenn ich dann mit meinem 2 acc das abbaue steht da immernoch 0/2
        ich setzte das obsidian mit jail setup add aber wenn ich dann mit meinem 2 acc das abbaue steht da immernoch 0/2
        ich setzte das obsidian mit jail setup add aber wenn ich dann mit meinem 2 acc das abbaue steht da immernoch 0/2
        ich setzte das obsidian mit jail setup add aber wenn ich dann mit meinem 2 acc das abbaue steht da immernoch 0/2
        ich setzte das obsidian mit jail setup add aber wenn ich dann mit meinem 2 acc das abbaue steht da immernoch 0/2


         */

        Player online = t.getPlayer();
        if (online != null) {
            jm.restorePlayerState(online);
            online.sendMessage(pfx() + c("&aDu wurdest aus dem Jail entlassen."));
        }

        String name = t.getName() != null ? t.getName() : id.toString().substring(0, 8);

        staff.sendMessage(pfx() + c("&a" + name + " &awurde via Jail-GUI entjailt."));
        hm.add(id, "UNJAIL", staff.getName(), 0, "GUI-UNJAIL");
        dl.log("UNJAIL", name, staff.getName(), "-", "GUI-UNJAIL");
    }

    private void handleJailGuiClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player staff)) return;

        String title = e.getView().getTitle();
        String plain = ChatColor.stripColor(title);
        if (plain == null || !plain.startsWith("Jail-Liste")) return;

        e.setCancelled(true);

        ItemStack item = e.getCurrentItem();
        if (item == null || item.getType() == Material.AIR) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        String uuidStr = meta.getPersistentDataContainer().get(jailKey, PersistentDataType.STRING);
        if (uuidStr == null) return;

        UUID id;
        try {
            id = UUID.fromString(uuidStr);
        } catch (IllegalArgumentException ex) {
            return;
        }

        ClickType click = e.getClick();

        if (click.isRightClick()) {
            unjailFromGui(staff, id);
            Bukkit.getScheduler().runTask(this, () -> openJailList(staff));
            return;
        }

        if (click.isLeftClick()) {
            OfflinePlayer t = Bukkit.getOfflinePlayer(id);
            String name = t.getName() != null ? t.getName() : id.toString().substring(0, 8);
            boolean jailed = jm.isJailed(id);
            JailManager.ObsiTask task = jm.getTask(id);

            staff.sendMessage(pfx() + c("&eJail-Info: &f" + name));
            staff.sendMessage(pfx() + c("&7Jailed: " + (jailed ? "&aJa" : "&cNein")));
            staff.sendMessage(pfx() + c("&7Online: " + (t.isOnline() ? "&aJa" : "&cNein")));

            if (task != null) {
                int left = Math.max(0, task.required - task.progress);
                staff.sendMessage(pfx() + c("&7Obsidian: &e" + task.progress + "&7/&e" + task.required));
                staff.sendMessage(pfx() + c("&7Rest: &e" + left + " Blöcke &8(~" + estimateObsiTime(left) + ")"));
            } else {
                staff.sendMessage(pfx() + c("&7Obsidian: &cKeine Obsidian-Strafe aktiv"));
            }
        }
    }


    class BanCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            return doBan(s, l, a);
        }
    }

    class UnbanCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.unban")) return true;
            if (a.length < 1) {
                s.sendMessage(pfx() + c("&cUsage: /unban NAME"));
                return true;
            }
            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }
            Bukkit.getBanList(BanList.Type.NAME).pardon(t.getName());
            s.sendMessage(pfx() + c("&a" + t.getName() + " entbannt."));
            hm.add(t.getUniqueId(), "UNBAN", s.getName(), 0, "-");
            dl.log("UNBAN", t.getName(), s.getName(), "-", "-");
            return true;
        }
    }

    class BanListCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.banlist")) return true;

            Set<BanEntry> bans = Bukkit.getBanList(BanList.Type.NAME).getBanEntries();
            if (bans.isEmpty()) {
                s.sendMessage(pfx() + c("&7Keine aktiven Bans."));
                return true;
            }

            SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy HH:mm");
            s.sendMessage(pfx() + c("&eBanlist (&f" + bans.size() + "&e):"));
            for (BanEntry e : bans) {
                String exp = e.getExpiration() == null ? "permanent" : df.format(e.getExpiration());
                s.sendMessage(c("&7- &f" + e.getTarget() + " &8| &e" + exp + " &8| &7" + e.getReason()));
            }
            return true;
        }
    }

    class MuteCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.mute")) return true;
            if (a.length < 3) {
                s.sendMessage(pfx() + c("&cUsage: /mute NAME DAUER GRUND"));
                return true;
            }
            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }
            if (bypass(t, "vulcano.mute.bypass")) {
                s.sendMessage(pfx() + c("&cDieser Spieler kann nicht gemutet werden."));
                return true;
            }

            long dur = Dur.parse(a[1]);
            if (dur == Long.MIN_VALUE) {
                s.sendMessage(pfx() + c("&cUngültige Dauer."));
                return true;
            }

            String reason = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
            pm.mute(t.getUniqueId(), dur, s.getName(), reason);

            String dTxt = dur < 0 ? "permanent" : Dur.fmt(dur);
            s.sendMessage(pfx() + c("&a" + t.getName() + " gemutet für &e" + dTxt + "&a."));

            hm.add(t.getUniqueId(), "MUTE", s.getName(), dur, reason);
            dl.log("MUTE", t.getName(), s.getName(), dTxt, reason);

            Player tp = Bukkit.getPlayer(t.getUniqueId());
            if (tp != null) {
                tp.sendMessage(pfx() + c("&cDu wurdest gemutet für &e" + dTxt + "&c."));
                tp.sendMessage(pfx() + c("&7Grund: &f" + reason));
            }
            return true;
        }
    }

    class UnmuteCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.unmute")) return true;
            if (a.length < 1) {
                s.sendMessage(pfx() + c("&cUsage: /unmute NAME"));
                return true;
            }
            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }

            pm.unmute(t.getUniqueId());
            s.sendMessage(pfx() + c("&a" + t.getName() + " entmutet."));
            hm.add(t.getUniqueId(), "UNMUTE", s.getName(), 0, "-");
            dl.log("UNMUTE", t.getName(), s.getName(), "-", "-");
            return true;
        }
    }

    class MuteInfoCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.muteinfo")) return true;
            if (a.length < 1) {
                s.sendMessage(pfx() + c("&cUsage: /muteinfo NAME"));
                return true;
            }
            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }

            PunishManager.Mute m = pm.getMute(t.getUniqueId());
            if (m == null || !pm.isMuted(t.getUniqueId())) {
                s.sendMessage(pfx() + c("&a" + t.getName() + " ist nicht gemutet."));
                return true;
            }

            long left = pm.left(t.getUniqueId());
            String dTxt = left < 0 ? "permanent" : Dur.fmt(left);

            s.sendMessage(pfx() + c("&eMute-Info: &f" + t.getName()));
            s.sendMessage(pfx() + c("&7Restzeit: &e" + dTxt));
            s.sendMessage(pfx() + c("&7Von: &f" + m.by));
            s.sendMessage(pfx() + c("&7Grund: &f" + m.reason));
            return true;
        }
    }

    class KickCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.kick")) return true;
            if (a.length < 2) {
                s.sendMessage(pfx() + c("&cUsage: /kick NAME GRUND"));
                return true;
            }

            Player t = Bukkit.getPlayerExact(a[0]);
            if (t == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht online."));
                return true;
            }
            if (t.hasPermission("vulcano.kick.bypass")) {
                s.sendMessage(pfx() + c("&cDieser Spieler kann nicht gekickt werden."));
                return true;
            }

            String reason = String.join(" ", Arrays.copyOfRange(a, 1, a.length));
            t.kickPlayer(pfx() + c("&cDu wurdest gekickt.\n&7Grund: &f" + reason));
            s.sendMessage(pfx() + c("&a" + t.getName() + " gekickt."));
            hm.add(t.getUniqueId(), "KICK", s.getName(), 0, reason);
            dl.log("KICK", t.getName(), s.getName(), "-", reason);
            return true;
        }
    }

    class HistoryCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.history")) return true;
            if (a.length < 1) {
                s.sendMessage(pfx() + c("&cUsage: /history NAME"));
                return true;
            }
            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }

            List<HistoryManager.Entry> list = hm.get(t.getUniqueId());
            if (list.isEmpty()) {
                s.sendMessage(pfx() + c("&7Keine History für &f" + t.getName()));
                return true;
            }

            s.sendMessage(pfx() + c("&eHistory: &f" + t.getName()));
            int shown = 0;
            for (HistoryManager.Entry e : list) {
                if (shown++ >= 10) break;
                String d = e.duration < 0 ? "permanent" : (e.duration == 0 ? "-" : Dur.fmt(e.duration));
                s.sendMessage(c("&7- &f" + e.type + " &8| &e" + d + " &8| &7von &f" + e.by + " &8| &7" + e.reason + " &8| &7" + e.time));
            }
            return true;
        }
    }

    class WarnCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.warn")) return true;
            if (a.length < 2) {
                s.sendMessage(pfx() + c("&cUsage: /warn NAME GRUND"));
                return true;
            }

            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }
            if (bypass(t, "vulcano.warn.bypass")) {
                s.sendMessage(pfx() + c("&cDieser Spieler kann nicht gewarnt werden."));
                return true;
            }

            String reason = String.join(" ", Arrays.copyOfRange(a, 1, a.length));
            int count = wm.addWarn(t.getUniqueId(), s.getName(), reason);

            s.sendMessage(pfx() + c("&eWarned &f" + t.getName() + " &7(" + count + ")&e."));
            hm.add(t.getUniqueId(), "WARN", s.getName(), 0, reason);
            dl.log("WARN", t.getName(), s.getName(), "-", reason);

            Player tp = Bukkit.getPlayer(t.getUniqueId());
            if (tp != null) {
                tp.sendMessage(pfx() + c("&cDu wurdest verwarnt."));
                tp.sendMessage(pfx() + c("&7Grund: &f" + reason));
                tp.sendMessage(pfx() + c("&7Warns: &e" + count));
            }

            int max = getConfig().getInt("warns.max", 3);
            String autoType = getConfig().getString("warns.auto-punish", "mute");
            String autoDurStr = getConfig().getString("warns.auto-duration", "10m");
            long autoDur = Dur.parse(autoDurStr);

            if (count >= max) {
                wm.clearWarns(t.getUniqueId());

                if ("ban".equalsIgnoreCase(autoType)) {
                    doBan(s, "ban", new String[]{t.getName(), autoDurStr, "AutoBan nach Warns"});
                } else {
                    pm.mute(t.getUniqueId(), autoDur, "AutoPunish", "AutoMute nach Warns");
                    hm.add(t.getUniqueId(), "AUTOMUTE", "AutoPunish", autoDur, "AutoMute nach Warns");
                    dl.log("AUTOMUTE", t.getName(), "AutoPunish", Dur.fmt(autoDur), "AutoMute nach Warns");
                    if (tp != null) tp.sendMessage(pfx() + c("&cAutoMute wegen zu vielen Warns."));
                    s.sendMessage(pfx() + c("&cAutoMute ausgelöst (Warns reset)."));
                }
            }

            return true;
        }
    }

    class FreezeCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.freeze")) return true;
            if (a.length < 1) {
                s.sendMessage(pfx() + c("&cUsage: /freeze NAME"));
                return true;
            }

            Player t = Bukkit.getPlayerExact(a[0]);
            if (t == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht online."));
                return true;
            }
            if (t.hasPermission("vulcano.freeze.bypass")) {
                s.sendMessage(pfx() + c("&cDieser Spieler kann nicht gefreezed werden."));
                return true;
            }

            UUID id = t.getUniqueId();
            boolean on = frozen.add(id);
            if (!on) frozen.remove(id);

            s.sendMessage(pfx() + c(on ? "&aFreeze an für &f" + t.getName() : "&cFreeze aus für &f" + t.getName()));
            t.sendMessage(pfx() + c(on ? "&cDu wurdest gefreezed." : "&aDu bist nicht mehr gefreezed."));
            hm.add(id, on ? "FREEZE" : "UNFREEZE", s.getName(), 0, "-");
            dl.log(on ? "FREEZE" : "UNFREEZE", t.getName(), s.getName(), "-", "-");
            return true;
        }
    }

    class StaffChatCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.staffchat")) return true;

            if (a.length == 0) {
                UUID id = p.getUniqueId();
                boolean on = staffChatToggle.add(id);
                if (!on) staffChatToggle.remove(id);
                p.sendMessage(pfx() + c(on ? "&aStaffChat Toggle an." : "&cStaffChat Toggle aus."));
                return true;
            }

            sendStaffChat(p, String.join(" ", a));
            return true;
        }
    }

    class ClearChatCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.clearchat")) return true;
            for (int i = 0; i < 120; i++) Bukkit.broadcastMessage(" ");
            Bukkit.broadcastMessage(pfx() + c("&7Chat wurde von &f" + s.getName() + " &7geleert."));
            dl.log("CLEARCHAT", "all", s.getName(), "-", "-");
            return true;
        }
    }

    class SeenCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.seen")) return true;
            if (a.length < 1) {
                s.sendMessage(pfx() + c("&cUsage: /seen NAME"));
                return true;
            }

            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }
            SeenManager.SeenData d = sm.get(t.getUniqueId());
            if (d == null) {
                s.sendMessage(pfx() + c("&7Keine Daten für &f" + t.getName()));
                return true;
            }

            s.sendMessage(pfx() + c("&eSeen: &f" + t.getName()));
            s.sendMessage(pfx() + c("&7Online: &f" + (t.isOnline() ? "ja" : "nein")));
            s.sendMessage(pfx() + c("&7Letzte Welt: &f" + d.world));
            s.sendMessage(pfx() + c("&7Last Join: &f" + d.lastJoin));
            s.sendMessage(pfx() + c("&7Last Quit: &f" + d.lastQuit));
            return true;
        }
    }

    class InvSeeCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.invsee")) return true;
            if (a.length < 1) {
                p.sendMessage(pfx() + c("&cUsage: /invsee NAME"));
                return true;
            }
            Player t = Bukkit.getPlayerExact(a[0]);
            if (t == null) {
                p.sendMessage(pfx() + c("&cSpieler nicht online."));
                return true;
            }

            p.openInventory(t.getInventory());
            p.sendMessage(pfx() + c("&7Inventory von &f" + t.getName() + "&7 geöffnet."));
            return true;
        }
    }

    class EnderSeeCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.endersee")) return true;
            if (a.length < 1) {
                p.sendMessage(pfx() + c("&cUsage: /endersee NAME"));
                return true;
            }
            Player t = Bukkit.getPlayerExact(a[0]);
            if (t == null) {
                p.sendMessage(pfx() + c("&cSpieler nicht online."));
                return true;
            }

            p.openInventory(t.getEnderChest());
            p.sendMessage(pfx() + c("&7EnderChest von &f" + t.getName() + "&7 geöffnet."));
            return true;
        }
    }

    class TpCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.tp")) return true;
            if (a.length < 1) {
                p.sendMessage(pfx() + c("&cUsage: /tp NAME"));
                return true;
            }
            Player t = Bukkit.getPlayerExact(a[0]);
            if (t == null) {
                p.sendMessage(pfx() + c("&cSpieler nicht online."));
                return true;
            }

            p.teleport(t.getLocation(), PlayerTeleportEvent.TeleportCause.COMMAND);
            p.sendMessage(pfx() + c("&aTeleportiert zu &f" + t.getName()));
            return true;
        }
    }

    class TpHereCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.tphere")) return true;
            if (a.length < 1) {
                p.sendMessage(pfx() + c("&cUsage: /tphere NAME"));
                return true;
            }
            Player t = Bukkit.getPlayerExact(a[0]);
            if (t == null) {
                p.sendMessage(pfx() + c("&cSpieler nicht online."));
                return true;
            }

            t.teleport(p.getLocation(), PlayerTeleportEvent.TeleportCause.COMMAND);
            p.sendMessage(pfx() + c("&aGeholt: &f" + t.getName()));
            t.sendMessage(pfx() + c("&eDu wurdest zu &f" + p.getName() + " &egeholt."));
            return true;
        }
    }

    class GmCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.gm")) return true;

            if (a.length < 1) {
                p.sendMessage(pfx() + c("&cUsage: /gm 0/1/2/3 oder /gm survival/creative/adventure/spectator"));
                return true;
            }

            GameMode gm = null;
            String arg = a[0].toLowerCase(Locale.ROOT);

            switch (arg) {
                case "0":
                case "survival":
                case "s":
                    gm = GameMode.SURVIVAL;
                    break;
                case "1":
                case "creative":
                case "c":
                    gm = GameMode.CREATIVE;
                    break;
                case "2":
                case "adventure":
                case "a":
                    gm = GameMode.ADVENTURE;
                    break;
                case "3":
                case "spectator":
                case "spec":
                    gm = GameMode.SPECTATOR;
                    break;
            }

            if (gm == null) {
                p.sendMessage(pfx() + c("&cUsage: /gm 0/1/2/3 oder /gm survival/creative/adventure/spectator"));
                return true;
            }

            p.setGameMode(gm);
            p.sendMessage(pfx() + c("&aGamemode: &e" + gm.name().toLowerCase()));
            return true;
        }
    }

    class FlyCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.fly")) return true;

            boolean on = !p.getAllowFlight();
            p.setAllowFlight(on);
            if (!on && p.isFlying()) p.setFlying(false);

            p.sendMessage(pfx() + c(on ? "&aFly aktiviert." : "&cFly deaktiviert."));
            return true;
        }
    }

    class VanishCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.vanish")) return true;

            UUID id = p.getUniqueId();
            boolean on;

            if (vanished.contains(id)) {
                vanished.remove(id);
                for (Player o : Bukkit.getOnlinePlayers()) o.showPlayer(VulcanoManagementPlugin.this, p);
                on = false;
            } else {
                vanished.add(id);
                for (Player o : Bukkit.getOnlinePlayers())
                    if (!o.hasPermission("vulcano.vanish.see"))
                        o.hidePlayer(VulcanoManagementPlugin.this, p);
                on = true;
            }

            p.sendMessage(pfx() + c(on ? "&aVanish an." : "&cVanish aus."));
            return true;
        }
    }

    class ReportCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (a.length < 2) {
                p.sendMessage(pfx() + c("&cUsage: /report NAME GRUND"));
                return true;
            }

            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                p.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }

            String reason = String.join(" ", Arrays.copyOfRange(a, 1, a.length));
            rm.addReport(p.getUniqueId(), t.getUniqueId(), reason);

            p.sendMessage(pfx() + c("&aReport gesendet gegen &f" + t.getName() + "&a."));

            String staffLine = "&c[REPORT] &f" + p.getName() + " &7-> &f" + t.getName() + " &8| &7" + reason;
            for (Player sp : Bukkit.getOnlinePlayers()) {
                if (sp.hasPermission("vulcano.reports.see")) sp.sendMessage(pfx() + c(staffLine));
            }
            dl.log("REPORT", t.getName(), p.getName(), "-", reason);
            return true;
        }
    }

    class ReportsCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.reports.see")) return true;

            ReportManager.Status filter = ReportManager.Status.OPEN;
            if (a.length >= 1) {
                String arg = a[0].toLowerCase(Locale.ROOT);
                if (arg.equals("closed")) filter = ReportManager.Status.CLOSED;
                else if (arg.equals("all")) filter = null;
            }

            var reps = rm.getReports(filter);
            if (reps.isEmpty()) {
                p.sendMessage(pfx() + c("&7Keine Reports."));
                return true;
            }

            p.sendMessage(pfx() + c("&eReports (&f" + reps.size() + "&e) " +
                    (filter == null ? "&7(all)" : filter == ReportManager.Status.OPEN ? "&a(open)" : "&7(closed)") + ":"));

            int shown = 0;
            for (var r : reps) {
                if (shown++ >= 15) break;
                OfflinePlayer t = Bukkit.getOfflinePlayer(r.target());
                OfflinePlayer rep = Bukkit.getOfflinePlayer(r.reporter());
                String tn = t.getName() == null ? r.target().toString().substring(0, 8) : t.getName();
                String rn = rep.getName() == null ? r.reporter().toString().substring(0, 8) : rep.getName();
                p.sendMessage(c("&7- &f" + tn + " &8| &7von &e" + rn + " &8| &7" + r.reason() + " &8| &7" + r.time()));
            }

            reportsGui.open(p, filter);
            return true;
        }
    }

    class JailCmd implements CommandExecutor {

        @Override
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.jail")) return true;

            if (a.length == 0 || a[0].equalsIgnoreCase("help")) {
                sendHelp(s);
                return true;
            }

            if (a[0].equalsIgnoreCase("setup")) {
                if (!(s instanceof Player p)) {
                    s.sendMessage(pfx() + c("&cNur Spieler können Jail-Setup benutzen."));
                    return true;
                }
                if (a.length < 2) {
                    p.sendMessage(pfx() + c("&cUsage: /jail setup <add|clear>"));
                    return true;
                }

                if (a[1].equalsIgnoreCase("add")) {
                    Location loc = p.getLocation().getBlock().getLocation();
                    jm.addObsidianBlock(loc);
                    loc.getBlock().setType(Material.OBSIDIAN);
                    p.sendMessage(pfx() + c("&aObsidian-Strafblock bei &f"
                            + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ()
                            + " &agesetzt."));
                    return true;
                }

                if (a[1].equalsIgnoreCase("clear")) {
                    jm.clearObsidianBlocks();
                    p.sendMessage(pfx() + c("&aAlle Obsidian-Strafblöcke entfernt."));
                    return true;
                }

                p.sendMessage(pfx() + c("&cUsage: /jail setup <add|clear>"));
                return true;
            }

            if (a[0].equalsIgnoreCase("list")) {
                if (!(s instanceof Player p)) {
                    s.sendMessage(pfx() + c("&cNur Spieler können die Jail-Liste öffnen."));
                    return true;
                }
                openJailList(p);
                return true;
            }

            if (a[0].equalsIgnoreCase("info")) {
                if (a.length < 2) {
                    s.sendMessage(pfx() + c("&cUsage: /jail info NAME"));
                    return true;
                }
                OfflinePlayer t = off(a[1]);
                if (t.getName() == null) {
                    s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                    return true;
                }

                UUID id = t.getUniqueId();
                boolean jailed = jm.isJailed(id);
                JailManager.ObsiTask task = jm.getTask(id);

                s.sendMessage(pfx() + c("&eJail-Info: &f" + t.getName()));
                s.sendMessage(pfx() + c("&7Jailed: " + (jailed ? "&aJa" : "&cNein")));
                if (task != null) {
                    int left = Math.max(0, task.required - task.progress);
                    s.sendMessage(pfx() + c("&7Obsidian: &e" + task.progress + "&7/&e" + task.required));
                    s.sendMessage(pfx() + c("&7Rest: &e" + left + " Blöcke &8(~" + estimateObsiTime(left) + ")"));
                } else {
                    s.sendMessage(pfx() + c("&7Obsidian: &cKeine Obsidian-Strafe aktiv"));
                }
                return true;
            }

            if (a.length < 2) {
                s.sendMessage(pfx() + c("&cUsage: /jail NAME ANZAHL"));
                return true;
            }

            Player t = Bukkit.getPlayerExact(a[0]);
            if (t == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht online."));
                return true;
            }
            if (t.hasPermission("vulcano.jail.bypass")) {
                s.sendMessage(pfx() + c("&cDieser Spieler kann nicht gejailt werden."));
                return true;
            }

            int count;
            try {
                count = Integer.parseInt(a[1]);
            } catch (NumberFormatException ex) {
                s.sendMessage(pfx() + c("&cUngültige Anzahl."));
                return true;
            }
            if (count <= 0) {
                s.sendMessage(pfx() + c("&cAnzahl muss > 0 sein."));
                return true;
            }

            UUID id = t.getUniqueId();

            ItemStack pick = new ItemStack(Material.GOLDEN_PICKAXE);
            ItemMeta meta = pick.getItemMeta();
            if (meta != null) {
                meta.addEnchant(Enchantment.EFFICIENCY, 3, true);
                meta.setDisplayName(ChatColor.GREEN + "Jail-Goldspitzhacke (Effi III)");
                pick.setItemMeta(meta);
            }

            jm.startTask(id, count);
            jm.applyObsiInventory(t, pick);
            t.teleport(jm.getJailLocation());

            String est = estimateObsiTime(count);

            s.sendMessage(pfx() + c("&aObsidian-Strafe gestartet für &f" + t.getName()
                    + " &7(" + count + " Blöcke, ca. " + est + ")"));
            t.sendMessage(pfx() + c("&cDu musst &e" + count + " Obsidian-Blöcke &cabbauen, "
                    + "um das Jail zu verlassen."));
            t.sendMessage(pfx() + c("&7Nur die gesetzten Obsidian-Blöcke zählen und nur mit Effizienz-III-Goldspitzhacke!"));

            hm.add(id, "JAIL_OBSI", s.getName(), 0, "Obsidian-Strafe " + count + " Blöcke");
            dl.log("JAIL_OBSI", t.getName(), s.getName(), String.valueOf(count), "Obsidian-Strafe");

            return true;
        }

        private void sendHelp(CommandSender s) {
            s.sendMessage(pfx() + c("&eJail-Commands:"));
            s.sendMessage(pfx() + c("&7/jail NAME ANZAHL &8- &fObsidian-Strafe starten"));
            s.sendMessage(pfx() + c("&7/jail setup add &8- &fBlock unter dir als Obsi-Strafblock setzen"));
            s.sendMessage(pfx() + c("&7/jail setup clear &8- &falle Obsi-Strafblöcke löschen"));
            s.sendMessage(pfx() + c("&7/jail list &8- &fJail-GUI mit allen Spielern"));
            s.sendMessage(pfx() + c("&7/jail info NAME &8- &fJail-Status eines Spielers"));
            s.sendMessage(pfx() + c("&7/unjail NAME &8- &fSpieler aus dem Jail entlassen"));
        }
    }

    class UnjailCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.jail")) return true;
            if (a.length < 1) {
                s.sendMessage(pfx() + c("&cUsage: /unjail NAME"));
                return true;
            }

            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }

            UUID id = t.getUniqueId();
            jm.unjail(id);
            if (jm.hasTask(id)) {
                jm.clearTask(id);
            }

            Player online = t.getPlayer();
            if (online != null) {
                jm.restorePlayerState(online);
            }

            s.sendMessage(pfx() + c("&a" + t.getName() + " entjailt."));
            hm.add(id, "UNJAIL", s.getName(), 0, "-");
            dl.log("UNJAIL", t.getName(), s.getName(), "-", "-");
            return true;
        }
    }

    class StaffModeCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.staffmode")) return true;

            boolean on = stm.toggle(p);
            p.sendMessage(pfx() + c(on ? "&aStaffmode aktiviert." : "&cStaffmode deaktiviert."));
            return true;
        }
    }

    class PunishCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.punish")) return true;
            if (a.length < 1) {
                p.sendMessage(pfx() + c("&cUsage: /punish NAME"));
                return true;
            }

            Player t = Bukkit.getPlayerExact(a[0]);
            if (t == null) {
                OfflinePlayer off = Bukkit.getOfflinePlayer(a[0]);
                if (off.getName() == null) {
                    p.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                    return true;
                }
                p.sendMessage(pfx() + c("&cSpieler ist offline."));
                return true;
            }

            punishGui.open(p, t);
            return true;
        }
    }

    class StaffListCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage(pfx() + c("&cNur Spieler."));
                return true;
            }
            if (!perm(s, "vulcano.stafflist")) return true;

            String staffPerm = getConfig().getString("stafflist.staff-permission", "vulcano.staff");
            p.sendMessage(pfx() + c("&eOnline Staff:"));

            int count = 0;
            for (Player sp : Bukkit.getOnlinePlayers()) {
                if (!sp.isOp() && !sp.hasPermission(staffPerm)) continue;
                boolean v = vanished.contains(sp.getUniqueId());
                boolean smode = stm.isActive(sp);
                p.sendMessage(c("&7- &f" + sp.getName()
                        + " &8| &7Vanish: " + (v ? "&aON" : "&cOFF")
                        + " &8| &7Staffmode: " + (smode ? "&aON" : "&cOFF")
                        + " &8| &7Welt: &f" + sp.getWorld().getName()));
                count++;
            }

            if (count == 0) p.sendMessage(pfx() + c("&7Kein Staff online."));
            return true;
        }
    }

    class XrayCheckCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.xraycheck")) return true;
            if (a.length < 1) {
                s.sendMessage(pfx() + c("&cUsage: /xraycheck NAME"));
                return true;
            }

            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }
            if (!t.isOnline()) {
                s.sendMessage(pfx() + c("&cSpieler muss online sein."));
                return true;
            }

            Player p = (Player) t;

            int dia = p.getStatistic(Statistic.MINE_BLOCK, Material.DIAMOND_ORE)
                    + p.getStatistic(Statistic.MINE_BLOCK, Material.DEEPSLATE_DIAMOND_ORE);

            int ancient = p.getStatistic(Statistic.MINE_BLOCK, Material.ANCIENT_DEBRIS);

            int common = p.getStatistic(Statistic.MINE_BLOCK, Material.STONE)
                    + p.getStatistic(Statistic.MINE_BLOCK, Material.DEEPSLATE)
                    + p.getStatistic(Statistic.MINE_BLOCK, Material.NETHERRACK)
                    + p.getStatistic(Statistic.MINE_BLOCK, Material.END_STONE);

            double ratio = common == 0 ? 0 : (dia / (double) common) * 1000.0;

            s.sendMessage(pfx() + c("&eXrayCheck: &f" + p.getName()));
            s.sendMessage(pfx() + c("&7Diamant-Erze: &b" + dia));
            s.sendMessage(pfx() + c("&7Ancient Debris: &c" + ancient));
            s.sendMessage(pfx() + c("&7Blöcke (Stone/Deepslate/...): &f" + common));
            s.sendMessage(pfx() + c("&7Dia pro 1000 Blöcke: &e" + String.format(Locale.US, "%.2f", ratio)));
            return true;
        }
    }

    class AltsCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.alts")) return true;
            if (a.length < 1) {
                s.sendMessage(pfx() + c("&cUsage: /alts NAME"));
                return true;
            }

            OfflinePlayer t = off(a[0]);
            if (t.getName() == null) {
                s.sendMessage(pfx() + c("&cSpieler nicht gefunden."));
                return true;
            }

            AltManager.AltInfo info = am.getAltInfo(t.getUniqueId());

            s.sendMessage(pfx() + c("&eAlts für &f" + t.getName()));
            s.sendMessage(pfx() + c("&7IPs: &f" + String.join(", ", info.ips())));

            if (info.entries().isEmpty()) {
                s.sendMessage(pfx() + c("&7Keine Alts gefunden."));
                return true;
            }

            for (AltManager.AltEntry e : info.entries()) {
                String ban = e.banned() ? "&cBANNED" : "&aOK";
                s.sendMessage(c("&7- &f" + e.name()
                        + " &8| &7IP: &f" + e.lastIp()
                        + " &8| &7Seen: &f" + new Date(e.lastSeen())
                        + " &8| " + ban));
            }
            return true;
        }
    }

    class SlowChatCmd implements CommandExecutor {
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!perm(s, "vulcano.slowchat")) return true;

            if (a.length < 1) {
                s.sendMessage(pfx() + c("&7Slowchat: &e" + slowchatSec + "s"));
                s.sendMessage(pfx() + c("&7Usage: /slowchat <sekunden|off>"));
                return true;
            }

            if (a[0].equalsIgnoreCase("off") || a[0].equalsIgnoreCase("0")) {
                slowchatSec = 0;
                Bukkit.broadcastMessage(pfx() + c("&aSlowchat deaktiviert."));
                return true;
            }

            try {
                slowchatSec = Math.max(1, Integer.parseInt(a[0]));
                Bukkit.broadcastMessage(pfx() + c("&eSlowchat aktiviert: &f" + slowchatSec + "s pro Nachricht."));
            } catch (NumberFormatException ex) {
                s.sendMessage(pfx() + c("&cUngültige Zahl."));
            }
            return true;
        }
    }
}
