package net.chickensmp.dungeons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.sound.SoundStop;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * Music in the dungeon world: quiet tracks in the Delvers' Hall, an own track for every boss fight.
 * The client gets sounds that follow the player. The hall has its own track in the server resource pack (chickensmp:music.dungeon_lobby),
 * players without the pack (Bedrock) hear the game's own tracks there.
 * Sounds stop on the client when its player entity is replaced (respawn, world change) - then the track starts again.
 */
final class Music implements Listener {
    private record Track(Key sound, long ms, float volume) {}

    private static final class Playing {
        String zone;
        int index;
        Track track;
        long endsAt, quietAt;
    }

    private final Dungeons pl;
    private final Map<String, List<Track>> zones = new HashMap<>();
    private final Map<UUID, Playing> playing = new HashMap<>();
    private final Map<UUID, Long> notBefore = new HashMap<>();
    private final Map<UUID, Object[]> preview = new HashMap<>(); // zone, until
    private final java.util.Set<UUID> hinted = new java.util.HashSet<>();
    private Sound.Source source = Sound.Source.RECORD;
    private boolean enabled;
    private long gapMs;
    private BukkitTask task;

    Music(Dungeons pl) {
        this.pl = pl;
        load(pl.getConfig());
        task = Bukkit.getScheduler().runTaskTimer(pl, this::tick, 20L, 10L);
    }

    void load(FileConfiguration c) {
        for (UUID u : new ArrayList<>(playing.keySet())) stop(Bukkit.getPlayer(u), u);
        zones.clear();
        enabled = c.getBoolean("music.enabled", true);
        gapMs = Math.max(0, c.getLong("music.lobby-pause-seconds", 6)) * 1000;
        source = switch (c.getString("music.category", "RECORDS").toUpperCase(Locale.ROOT)) {
            case "MUSIC" -> Sound.Source.MUSIC;
            case "AMBIENT" -> Sound.Source.AMBIENT;
            case "MASTER" -> Sound.Source.MASTER;
            default -> Sound.Source.RECORD;
        };
        read(c, "lobby", "music.lobby");
        read(c, "lobby-without-pack", "music.lobby-without-pack");
        for (String st : List.of("molten", "frost", "void")) read(c, st, "music.boss." + st);
    }

    private void read(FileConfiguration c, String zone, String path) {
        List<Track> l = new ArrayList<>();
        for (Map<?, ?> m : c.getMapList(path)) {
            try {
                Key k = Key.key(String.valueOf(m.get("sound")).toLowerCase(Locale.ROOT));
                double sec = Double.parseDouble(String.valueOf(m.get("seconds")));
                double vol = m.get("volume") == null ? 0.5 : Double.parseDouble(String.valueOf(m.get("volume")));
                if (sec >= 1 && vol > 0) l.add(new Track(k, (long) (sec * 1000), (float) Math.min(1, vol)));
            } catch (Exception e) {
                pl.getLogger().warning(path + ": can't read " + m + " (sound, seconds and volume are needed)");
            }
        }
        zones.put(zone, l);
    }

    // ------------------------------------------------------------------ which music

    private String zone(Player p) {
        UUID u = p.getUniqueId();
        Object[] pv = preview.get(u);
        if (pv != null) {
            if (System.currentTimeMillis() < (long) pv[1]) return (String) pv[0];
            preview.remove(u);
        }
        if (!enabled || p.isDead() || p.getWorld() != pl.world || !pl.store.music(u)) return null;
        Run r = pl.runOf.get(u);
        if (r != null) return r.state == Run.State.BOSS ? r.style() : null;
        return pl.lobby != null && pl.lobby.inHall(p.getLocation()) ? "lobby" : null;
    }

    private void tick() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID u = p.getUniqueId();
            Playing cur = playing.get(u);
            String z = zone(p);
            if ("lobby".equals(z) && !pl.screens.has(p) && !zones.getOrDefault("lobby-without-pack", List.of()).isEmpty()) z = "lobby-without-pack"; // our own track is in the resource pack
            if (z != null && zones.getOrDefault(z, List.of()).isEmpty()) z = null;
            if (z == null) {
                if (cur != null) stop(p, u);
                continue;
            }
            if (now < notBefore.getOrDefault(u, 0L)) continue;
            if (cur == null || !cur.zone.equals(z)) {
                if (cur != null) stop(p, u);
                cur = new Playing();
                cur.zone = z;
                cur.index = z.startsWith("lobby") ? ThreadLocalRandom.current().nextInt(zones.get(z).size()) : 0;
                playing.put(u, cur);
                play(p, cur, now);
                if (z.startsWith("lobby") && hinted.add(u)) Txt.bar(p, "&7♪ Music on &8• " + Txt.YELLOW + "/dungeon music &7turns it off");
            } else if (now >= cur.endsAt + (z.startsWith("lobby") ? gapMs : 0)) {
                cur.index = (cur.index + 1) % zones.get(z).size();
                play(p, cur, now);
            } else if (now >= cur.quietAt) quiet(p, cur, now);
        }
    }

    private void play(Player p, Playing c, long now) {
        List<Track> l = zones.get(c.zone);
        c.track = l.get(Math.min(c.index, l.size() - 1));
        c.endsAt = now + c.track.ms();
        quiet(p, c, now);
        p.playSound(Sound.sound(c.track.sound(), source, c.track.volume(), 1f), Sound.Emitter.self());
    }

    /** The game's own background music must not play over ours. */
    private void quiet(Player p, Playing c, long now) {
        c.quietAt = now + 10_000;
        if (source != Sound.Source.MUSIC) p.stopSound(SoundStop.source(Sound.Source.MUSIC));
    }

    private void stop(Player p, UUID u) {
        Playing c = playing.remove(u);
        if (c != null && c.track != null && p != null) p.stopSound(SoundStop.namedOnSource(c.track.sound(), source));
    }

    // ------------------------------------------------------------------ commands

    /** /dungeon music [on|off] */
    void toggle(Player p, String arg) {
        boolean on = arg == null ? !pl.store.music(p.getUniqueId()) : arg.equalsIgnoreCase("on");
        pl.store.setMusic(p.getUniqueId(), on);
        Txt.msg(p, "&fDungeon music is now " + (on ? Txt.GREEN + "ON" : Txt.RED + "OFF") + "&f.");
        tick();
    }

    /** /dungeon admin music <lobby|molten|frost|void|stop> - listen to a track anywhere */
    void preview(Player p, String zone) {
        if (zone.equals("stop") || zones.getOrDefault(zone, List.of()).isEmpty()) {
            preview.remove(p.getUniqueId());
            tick();
            Txt.msg(p, zone.equals("stop") ? "&fPreview stopped." : Txt.RED + "No music is set for " + zone + ".");
            return;
        }
        stop(p, p.getUniqueId());
        preview.put(p.getUniqueId(), new Object[] {zone, System.currentTimeMillis() + 60_000});
        tick();
        Playing c = playing.get(p.getUniqueId());
        Txt.msg(p, "&fPlaying " + Txt.YELLOW + (c == null ? zone : c.track.sound().value()) + " &ffor 60 seconds. " + Txt.YELLOW + "/dungeon admin music stop");
    }

    // ------------------------------------------------------------------ the client starts over

    private void again(Player p, long ms) {
        playing.remove(p.getUniqueId());
        notBefore.put(p.getUniqueId(), System.currentTimeMillis() + ms);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        stop(e.getPlayer(), e.getPlayer().getUniqueId());
        again(e.getPlayer(), 1500);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        again(e.getPlayer(), 1000);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        playing.remove(u);
        notBefore.remove(u);
        preview.remove(u);
        hinted.remove(u);
    }

    void shutdown() {
        if (task != null) task.cancel();
        for (UUID u : new ArrayList<>(playing.keySet())) stop(Bukkit.getPlayer(u), u);
    }
}
