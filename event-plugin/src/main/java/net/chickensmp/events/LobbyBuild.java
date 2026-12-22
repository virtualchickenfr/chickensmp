package net.chickensmp.events;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.CommandSender;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * /event lobbybuild: places the event island (lobby3.gz, made by server-config/event_lobby/gen3.py) into the event lobby.
 * A block is only changed when it still is what the generator expects, so everything staff built since then stays.
 * What was there before is saved, /event lobbybuild undo puts it back.
 */
final class LobbyBuild {
    private record Change(int x, int y, int z, int old, int now) {}

    private final EventsPlugin plugin;
    private boolean busy;

    LobbyBuild(EventsPlugin plugin) {
        this.plugin = plugin;
    }

    private File undoFile() {
        return new File(plugin.getDataFolder(), "lobby-build-undo.gz");
    }

    /** How much of the island is really there (loads its chunks). */
    void check(CommandSender s) {
        World w = plugin.lobby.world();
        try (InputStream raw = plugin.getResource("lobby3.gz")) {
            if (w == null || raw == null) return;
            DataInputStream in = new DataInputStream(new GZIPInputStream(raw, 1 << 16));
            int np = in.readInt(), n = in.readInt(), ok = 0;
            BlockData[] pal = new BlockData[np];
            for (int i = 0; i < np; i++) pal[i] = Bukkit.createBlockData(in.readUTF());
            Map<String, Integer> bad = new java.util.TreeMap<>();
            for (int i = 0; i < n; i++) {
                int x = in.readShort(), y = in.readShort(), z = in.readShort();
                in.readUnsignedShort();
                BlockData want = pal[in.readUnsignedShort()], cur = w.getBlockData(x, y, z);
                if (want.getMaterial() == cur.getMaterial()) ok++;
                else bad.merge(want.getMaterial() + ">" + cur.getMaterial(), 1, Integer::sum);
            }
            Text.msg(s, "Island: " + Text.YELLOW + ok + "&f/" + n + " blocks in place." + (bad.isEmpty() ? "" : " &7" + bad));
        } catch (IOException e) {
            Text.msg(s, "&c" + e.getMessage());
        }
    }

    void run(CommandSender s, boolean undo) {
        World w = plugin.lobby.world();
        if (w == null) { Text.msg(s, "&cThe event lobby world is not loaded."); return; }
        if (busy) { Text.msg(s, "&cAlready building."); return; }
        if (undo && !undoFile().isFile()) { Text.msg(s, "&cThere is nothing to undo."); return; }
        if (!undo && undoFile().isFile()) { Text.msg(s, "&cThe island is already placed. Use /event lobbybuild undo first."); return; }
        List<String> pal = new ArrayList<>();
        List<Change> all = new ArrayList<>();
        try (InputStream raw = undo ? new FileInputStream(undoFile()) : plugin.getResource("lobby3.gz")) {
            if (raw == null) { Text.msg(s, "&cNo island in this version."); return; }
            DataInputStream in = new DataInputStream(new GZIPInputStream(raw, 1 << 16));
            int np = in.readInt(), n = in.readInt();
            for (int i = 0; i < np; i++) pal.add(in.readUTF());
            for (int i = 0; i < n; i++) all.add(new Change(in.readShort(), in.readShort(), in.readShort(), in.readUnsignedShort(), in.readUnsignedShort()));
        } catch (IOException e) {
            Text.msg(s, "&cCouldn't read the island: " + e.getMessage());
            return;
        }
        BlockData[] data = new BlockData[pal.size()];
        for (int i = 0; i < data.length; i++) data[i] = Bukkit.createBlockData(pal.get(i));
        busy = true;
        Set<Long> chunks = new HashSet<>();
        for (Change c : all) chunks.add(((long) (c.x >> 4) << 32) ^ ((c.z >> 4) & 0xffffffffL));
        List<CompletableFuture<?>> loads = new ArrayList<>();
        for (long k : chunks) {
            int cx = (int) (k >> 32), cz = (int) k;
            loads.add(w.getChunkAtAsync(cx, cz, true).thenAccept(ch -> ch.addPluginChunkTicket(plugin)));
        }
        Text.msg(s, "Placing " + Text.YELLOW + all.size() + " &fblocks in " + chunks.size() + " chunks.");
        CompletableFuture.allOf(loads.toArray(new CompletableFuture[0])).whenComplete((v, err) -> Bukkit.getScheduler().runTask(plugin, () -> place(s, w, all, data, undo, chunks)));
    }

    private void place(CommandSender s, World w, List<Change> all, BlockData[] data, boolean undo, Set<Long> chunks) {
        Map<String, Integer> pal = new LinkedHashMap<>();
        List<int[]> before = new ArrayList<>();
        Map<Material, Integer> kept = new HashMap<>();
        new BukkitRunnable() {
            int i, skipped, done;

            @Override
            public void run() {
                long end = System.nanoTime() + 18_000_000L;
                while (i < all.size() && System.nanoTime() < end) {
                    Change c = all.get(i++);
                    Block b = w.getBlockAt(c.x, c.y, c.z);
                    BlockData cur = b.getBlockData(), want = data[c.now], old = data[c.old];
                    if (cur.equals(want)) continue;
                    boolean same = cur.getMaterial() == old.getMaterial() || cur.getMaterial().isAir() && old.getMaterial().isAir();
                    if (!same) {
                        skipped++;
                        kept.merge(cur.getMaterial(), 1, Integer::sum);
                        continue;
                    }
                    if (!undo) before.add(new int[]{c.x, c.y, c.z, pal.computeIfAbsent(want.getAsString(), k -> pal.size()), pal.computeIfAbsent(cur.getAsString(), k -> pal.size())});
                    b.setBlockData(want, false);
                    done++;
                }
                if (i < all.size()) return;
                cancel();
                busy = false;
                for (long k : chunks) w.removePluginChunkTicket((int) (k >> 32), (int) k, plugin);
                if (undo) {
                    if (!undoFile().renameTo(new File(plugin.getDataFolder(), "lobby-build-undone-" + System.currentTimeMillis() + ".gz"))) plugin.getLogger().warning("Couldn't rename the undo file.");
                } else save(pal, before);
                w.save();
                Text.msg(s, (undo ? "The old lobby is back: " : "Island placed: ") + Text.YELLOW + done + " &fblocks changed, " + Text.YELLOW + skipped + " &fleft alone because someone changed them." + (kept.isEmpty() ? "" : " &7" + kept));
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void save(Map<String, Integer> pal, List<int[]> before) {
        plugin.getDataFolder().mkdirs();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(undoFile()), 1 << 16))) {
            out.writeInt(pal.size());
            out.writeInt(before.size());
            for (String p : pal.keySet()) out.writeUTF(p);
            for (int[] b : before) {
                for (int k = 0; k < 5; k++) out.writeShort(b[k]);
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Couldn't write the undo file: " + e);
        }
    }
}
