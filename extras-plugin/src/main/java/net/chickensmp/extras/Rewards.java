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
    // owner join: type W for money
    private volatile long ownerUntil;
    private volatile String ownerName;
    private final Set<UUID> ownerClaimed = ConcurrentHashMap.newKeySet();
    private final Map<String, Long> ownerLastJoin = new ConcurrentHashMap<>();

    Rewards(Extras pl) { this.pl = pl; }

    private String pre() { return pl.getConfig().getString("prefix-shards", "&#A303F9&lSHARDS &r&7» &f"); }

    private void give(Player p, int amount) {
        String cmd = pl.getConfig().getString("rewards.shard-command", "shardmanager add {player} {amount}")
                .replace("{player}", p.getName()).replace("{amount}", String.valueOf(amount));
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onOwnerJoin(PlayerJoinEvent e) {
        if (!pl.getConfig().getBoolean("rewards.owner-join.enabled", true)) return;
        Player p = e.getPlayer();
        boolean owner = false;
        for (String n : pl.getConfig().getStringList("rewards.owner-join.owners")) if (n.equalsIgnoreCase(p.getName())) owner = true;
        if (!owner) return;
        long now = System.currentTimeMillis();
        long cd = pl.getConfig().getInt("rewards.owner-join.cooldown-minutes", 30) * 60000L;
        Long last = ownerLastJoin.get(p.getName().toLowerCase(Locale.ROOT));
        if (last != null && now - last < cd) return;
        ownerLastJoin.put(p.getName().toLowerCase(Locale.ROOT), now);
        int secs = pl.getConfig().getInt("rewards.owner-join.seconds", 60);
        String amount = pl.getConfig().getString("rewards.owner-join.amount-text", "100,000$");
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline()) return;
            ownerClaimed.clear();
            ownerName = p.getName();
            ownerUntil = System.currentTimeMillis() + secs * 1000L;
            String word = pl.getConfig().getString("keyall-claim.word", "w").toUpperCase(Locale.ROOT);
            for (String line : pl.getConfig().getStringList("rewards.owner-join.broadcast").isEmpty()
                    ? List.of("", "  &#1EB8E9&l\u262C OWNER ONLINE \u262C", "  &#FCE300{owner} &fjust joined! Type &#00FC00&l{word} &fin the next &#FCE300{seconds}s &fto get &#00FC00{amount}&f!", "")
                    : pl.getConfig().getStringList("rewards.owner-join.broadcast"))
                Bukkit.broadcast(Extras.c(line.replace("{owner}", p.getName()).replace("{word}", word)
                        .replace("{seconds}", String.valueOf(secs)).replace("{amount}", amount)));
            for (Player o : Bukkit.getOnlinePlayers()) o.playSound(o.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.4f);
        }, 40L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onOwnerW(AsyncChatEvent e) {
        if (System.currentTimeMillis() > ownerUntil) return;
        String msg = PlainTextComponentSerializer.plainText().serialize(e.message()).trim();
        if (!msg.equalsIgnoreCase(pl.getConfig().getString("keyall-claim.word", "w"))) return;
        Player p = e.getPlayer();
        if (p.getName().equalsIgnoreCase(ownerName)) return;
        if (!ownerClaimed.add(p.getUniqueId())) return;
        String amount = pl.getConfig().getString("rewards.owner-join.amount-text", "100,000$");
        String cmd = pl.getConfig().getString("rewards.owner-join.command", "moneymanager add {player} 100000").replace("{player}", p.getName());
        Bukkit.getScheduler().runTask(pl, () -> {
            if (!p.isOnline()) return;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            p.sendMessage(Extras.c(pl.getConfig().getString("prefix-money", "&#00FC00&lMONEY &r&7\u00bb &f") + "You got &#00FC00" + amount + " &ffor welcoming &#FCE300" + ownerName + "&f!"));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        });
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
