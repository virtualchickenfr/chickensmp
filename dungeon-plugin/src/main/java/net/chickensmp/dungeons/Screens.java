package net.chickensmp.dungeons;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

/**
 * Custom GUI screens: a small extra resource pack (only the dungeon screen glyphs, merged with the main pack's
 * default font by the client) is sent to every Java player after join. Players who loaded it get the textured
 * screens, everyone else (Bedrock, declined, failed) gets the normal text titles.
 */
final class Screens implements Listener {
    static final UUID PACK_ID = UUID.nameUUIDFromBytes("chickensmp-dungeons-gui".getBytes(StandardCharsets.UTF_8));
    static final String MAIN = "", DIFF_HOLLOW = "", DIFF_FROST = "", LOOT = "", SECRET = "", DIFF_VOID = "";

    private final Dungeons pl;
    private final Set<UUID> loaded = new HashSet<>();
    private byte[] sha;
    String shaHex = "";

    Screens(Dungeons pl) {
        this.pl = pl;
        try (InputStream in = pl.getResource("gui-pack.zip")) {
            if (in != null) {
                sha = MessageDigest.getInstance("SHA-1").digest(in.readAllBytes());
                shaHex = HexFormat.of().formatHex(sha);
            }
        } catch (Exception e) {
            pl.getLogger().warning("Couldn't read the GUI pack: " + e);
        }
    }

    boolean enabled() {
        return pl.getConfig().getBoolean("custom-screens") && sha != null && !url().isEmpty();
    }

    String url() {
        String u = pl.getConfig().getString("gui-pack.url");
        return u == null ? "" : u;
    }

    /** The server's own (required) resource pack already holds every dungeon texture, so the extra pack isn't needed. */
    boolean inMainPack() {
        return pl.getConfig().getBoolean("gui-pack.in-main-pack", true) && pl.getConfig().getBoolean("custom-screens") && Bukkit.isResourcePackRequired();
    }

    boolean has(Player p) {
        if (p == null) return false;
        if (inMainPack()) return !bedrock(p);
        return enabled() && loaded.contains(p.getUniqueId());
    }

    /** Inventory title: the screen glyph for players with the pack, else the text title. */
    String title(Player p, String glyph, String text) {
        return has(p) ? "&f" + glyph : text;
    }

    static boolean bedrock(Player p) {
        return p.getUniqueId().getMostSignificantBits() == 0; // Floodgate UUIDs
    }

    void send(Player p) {
        if (inMainPack() || !enabled() || !p.isOnline() || bedrock(p)) return;
        try {
            p.addResourcePack(PACK_ID, url(), sha, null, false);
        } catch (Throwable t) {
            pl.getLogger().warning("Couldn't send the GUI pack to " + p.getName() + ": " + t);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(pl, () -> send(p), Math.max(20, pl.getConfig().getLong("gui-pack.delay-ticks")));
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent e) {
        if (!PACK_ID.equals(e.getID())) return;
        UUID u = e.getPlayer().getUniqueId();
        switch (e.getStatus()) {
            case SUCCESSFULLY_LOADED -> loaded.add(u);
            case ACCEPTED, DOWNLOADED -> {
            }
            default -> {
                loaded.remove(u);
                if (pl.debug) pl.getLogger().info("GUI pack " + e.getStatus() + " for " + e.getPlayer().getName());
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        loaded.remove(e.getPlayer().getUniqueId());
    }

    int count() {
        return loaded.size();
    }

    void markLoaded(Player p) {
        loaded.add(p.getUniqueId());
    }
}
