package net.chickensmp.buywave;

import io.papermc.paper.event.player.AsyncChatEvent;
import me.clip.placeholderapi.expansion.Configurable;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * /buywave [player] [what he bought]: everyone who writes W or GG in chat within a minute gets $1,000,000 (once per wave).
 * For admins (chickensmp.buywave). A PlaceholderAPI expansion, so it can be loaded without a restart.
 * Settings: plugins/PlaceholderAPI/config.yml, expansions.chickenbuywave.
 */
public final class ChickenBuyWave extends PlaceholderExpansion implements Listener, Taskable, Configurable {
    private static final String PERM = "chickensmp.buywave", PRE = "&#00FC00&lBUYWAVE &r&7» &f";
    /** W, GG, also "w w", "WWW", "gg!" and "w gg" */
    private static final Pattern WORDS = Pattern.compile("(?:w+|g{2,})(?:[ !.]+(?:w+|g{2,}))*[ !.]*", Pattern.CASE_INSENSITIVE);
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder().character('&').hexCharacter('#').hexColors().build();

    private final Set<UUID> paid = ConcurrentHashMap.newKeySet();
    private volatile boolean open;
    private BukkitTask end;
    private Cmd cmd;

    @Override public String getIdentifier() { return "chickenbuywave"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String onRequest(OfflinePlayer p, String params) { return params.equals("open") ? String.valueOf(open) : null; }

    @Override public Map<String, Object> getDefaults() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("amount", 1000000);
        m.put("seconds", 60);
        m.put("command", "moneymanager add {player} {amount}");
        return m;
    }

    private static Component c(String s) { return LEGACY.deserialize(s); }
    private static Plugin host() { return Bukkit.getPluginManager().getPlugin("PlaceholderAPI"); }
    private int amount() { return Math.max(1, getInt("amount", 1000000)); }
    private String money() { return "&#00FC00$" + String.format(Locale.US, "%,d", amount()) + "&f"; }

    @Override public void start() {
        cmd = new Cmd();
        Bukkit.getCommandMap().register("chickensmp", cmd);
        Bukkit.getOnlinePlayers().forEach(Player::updateCommands);
    }

    @Override public void stop() {
        if (open) close();
        if (cmd == null) return;
        cmd.unregister(Bukkit.getCommandMap());
        Map<String, Command> known = Bukkit.getCommandMap().getKnownCommands();
        for (String k : List.of("buywave", "chickensmp:buywave")) if (known.get(k) == cmd) known.remove(k);
        cmd = null;
    }

    private final class Cmd extends Command {
        Cmd() {
            super("buywave", "Everyone who writes W or GG gets money", "/buywave [player] [item]", List.of());
            setPermission(PERM);
        }

        @Override public boolean execute(CommandSender s, String label, String[] a) {
            if (!testPermission(s)) return true;
            if (a.length == 1 && a[0].equalsIgnoreCase("stop")) {
                if (open) close(); else s.sendMessage(c("&cNo buy wave is running."));
                return true;
            }
            if (open) { s.sendMessage(c("&cA buy wave is already running. End it with /buywave stop")); return true; }
            begin(s, a);
            return true;
        }

        @Override public List<String> tabComplete(CommandSender s, String alias, String[] a) {
            if (a.length != 1 || !s.hasPermission(PERM)) return List.of();
            List<String> out = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) if (!(s instanceof Player v) || v.canSee(p)) out.add(p.getName());
            if (open) out.add("stop");
            out.removeIf(n -> !n.toLowerCase(Locale.ROOT).startsWith(a[0].toLowerCase(Locale.ROOT)));
            return out;
        }
    }

    private void begin(CommandSender s, String[] a) {
        int secs = Math.max(5, getInt("seconds", 60));
        String buyer = a.length > 0 ? a[0].replace("&", "") : null;
        String item = a.length > 1 ? String.join(" ", Arrays.copyOfRange(a, 1, a.length)).replace("&", "") : null;
        String who = buyer == null ? "&fSomeone just supported the server" : "&#00FC99" + buyer + " &fjust bought " + (item == null ? "something in the store" : "&#FCE300" + item);
        paid.clear();
        open = true;
        for (String l : List.of("", "  &#00FC00&lBUY WAVE", "  " + who, "  &fWrite &#FCE300&lW&r &for &#FCE300&lGG&r &fin chat within &#FCE300" + secs + "s &fand get " + money(), ""))
            Bukkit.broadcast(c(l));
        Title t = Title.title(c("&#00FC00&lBUY WAVE"), c("&fWrite &#FCE300&lW&r &for &#FCE300&lGG&r &fand get " + money()),
                Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(4), Duration.ofMillis(500)));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(t);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.2f);
        }
        host().getLogger().info("[BuyWave] started by " + s.getName() + (buyer == null ? "" : " for " + String.join(" ", a)) + ", " + amount() + " each, " + secs + "s");
        end = Bukkit.getScheduler().runTaskLater(host(), this::close, secs * 20L);
    }

    private void close() {
        open = false;
        if (end != null) { end.cancel(); end = null; }
        int n = paid.size();
        Bukkit.broadcast(c(PRE + "The buy wave is over. &#FCE300" + n + " &fplayer" + (n == 1 ? "" : "s") + " got " + money() + "."));
        host().getLogger().info("[BuyWave] over, " + n + " players paid");
    }

    // MONITOR and also cancelled messages: chat plugins may cancel the event and send the line themselves
    @EventHandler(priority = EventPriority.MONITOR)
    public void onChat(AsyncChatEvent e) {
        if (!open) return;
        if (!WORDS.matcher(PlainTextComponentSerializer.plainText().serialize(e.message()).trim()).matches()) return;
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(host(), () -> {
            if (!open || !p.isOnline() || !paid.add(p.getUniqueId())) return;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), getString("command", "moneymanager add {player} {amount}")
                    .replace("{player}", p.getName()).replace("{amount}", String.valueOf(amount())));
            p.sendMessage(c(PRE + "You got " + money() + "."));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        });
    }
}
