package net.chickensmp.extras;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Shards for welcoming new players and for player kills. */
final class Rewards implements Listener {
    private final Extras pl;
    /** new player uuid -> (join time, greeters) */
    private final Map<UUID, Long> fresh = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> greeted = new ConcurrentHashMap<>();
    private final Map<String, Long> killPairs = new HashMap<>();

    Rewards(Extras pl) { this.pl = pl; }

    private String pre() { return pl.getConfig().getString("prefix-shards", "&#A303F9&lSHARDS &r&7» &f"); }

    private void give(Player p, int amount) {
        String cmd = pl.getConfig().getString("rewards.shard-command", "shardmanager add {player} {amount}")
                .replace("{player}", p.getName()).replace("{amount}", String.valueOf(amount));
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        if (!pl.getConfig().getBoolean("rewards.welcome.enabled", true)) return;
        Player p = e.getPlayer();
        if (p.hasPlayedBefore()) return;
        fresh.put(p.getUniqueId(), System.currentTimeMillis());
        greeted.put(p.getUniqueId(), ConcurrentHashMap.newKeySet());
        int amount = pl.getConfig().getInt("rewards.welcome.shards", 100);
        int secs = pl.getConfig().getInt("rewards.welcome.seconds", 60);
        String hint = pl.getConfig().getString("rewards.welcome.hint",
                "  &fType &#00FC00welcome &fin the next &#FCE300{seconds}s &fto get &#A303F9{amount} shards&f!");
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            for (Player o : Bukkit.getOnlinePlayers()) if (!o.equals(p))
                o.sendMessage(Extras.c(hint.replace("{seconds}", String.valueOf(secs)).replace("{amount}", String.valueOf(amount)).replace("{player}", p.getName())));
        }, 3L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent e) {
        if (fresh.isEmpty()) return;
        String msg = PlainTextComponentSerializer.plainText().serialize(e.message()).toLowerCase(Locale.ROOT);
        boolean ok = false;
        for (String w : pl.getConfig().getStringList("rewards.welcome.words").isEmpty()
                ? List.of("welcome", "wlc", "willkommen", "wb") : pl.getConfig().getStringList("rewards.welcome.words"))
            if (msg.matches(".*\\b" + java.util.regex.Pattern.quote(w.toLowerCase(Locale.ROOT)) + "\\b.*")) { ok = true; break; }
        if (!ok) return;
        Player p = e.getPlayer();
        long now = System.currentTimeMillis(), win = pl.getConfig().getInt("rewards.welcome.seconds", 60) * 1000L;
        int amount = pl.getConfig().getInt("rewards.welcome.shards", 100);
        List<String> names = new ArrayList<>();
        for (Iterator<Map.Entry<UUID, Long>> it = fresh.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Long> en = it.next();
            if (now - en.getValue() > win) { it.remove(); greeted.remove(en.getKey()); continue; }
            if (en.getKey().equals(p.getUniqueId())) continue;
            Set<UUID> g = greeted.get(en.getKey());
            if (g == null || !g.add(p.getUniqueId())) continue;
            Player np = Bukkit.getPlayer(en.getKey());
            names.add(np == null ? "a new player" : np.getName());
        }
        if (names.isEmpty()) return;
        int total = amount * names.size();
        Bukkit.getScheduler().runTask(pl, () -> {
            if (!p.isOnline()) return;
            give(p, total);
            p.sendMessage(Extras.c(pre() + "You got &#A303F9" + total + " shards &ffor welcoming &#FCE300" + String.join(", ", names) + "&f!"));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        if (!pl.getConfig().getBoolean("rewards.kill.enabled", true)) return;
        Player v = e.getEntity(), k = v.getKiller();
        if (k == null || k.equals(v)) return;
        String w = v.getWorld().getName();
        for (String skip : pl.getConfig().getStringList("rewards.kill.skip-worlds-starting-with"))
            if (w.startsWith(skip)) return;
        if (!pl.getConfig().getBoolean("rewards.kill.allow-same-ip", false) && k.getAddress() != null && v.getAddress() != null
                && k.getAddress().getAddress().equals(v.getAddress().getAddress())) return; // same IP: no farming with alts
        long now = System.currentTimeMillis(), cd = pl.getConfig().getInt("rewards.kill.same-victim-cooldown-seconds", 300) * 1000L;
        String key = k.getUniqueId() + ":" + v.getUniqueId();
        Long last = killPairs.get(key);
        if (last != null && now - last < cd) return;
        killPairs.put(key, now);
        if (killPairs.size() > 5000) killPairs.values().removeIf(t -> now - t > cd);
        int amount = pl.getConfig().getInt("rewards.kill.shards", 75);
        give(k, amount);
        k.sendMessage(Extras.c(pre() + "&#A303F9+" + amount + " shards &ffor killing &#FCE300" + v.getName() + "&f."));
    }
}
