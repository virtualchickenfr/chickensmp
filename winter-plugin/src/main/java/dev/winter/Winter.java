package dev.winter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Snowable;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Snow;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.noise.SimplexNoiseGenerator;

/** Snow layers on everything that sees the sky, snowy biome and snowfall. Every change is written to undo.txt first. */
public final class Winter extends JavaPlugin implements Listener {
    private static final Set<Material> SEE_THROUGH = Set.of(Material.AIR, Material.CAVE_AIR, Material.VOID_AIR, Material.BARRIER, Material.LIGHT, Material.STRUCTURE_VOID);
    private static final Set<Material> SMALL_PLANTS = Set.of(Material.SHORT_GRASS, Material.FERN, Material.LEAF_LITTER, Material.PINK_PETALS, Material.WILDFLOWERS);
    private boolean busy;
    private Path undo;

    @Override public void onEnable() {
        saveDefaultConfig();
        undo = getDataFolder().toPath().resolve("undo.txt");
        getServer().getPluginManager().registerEvents(this, this);
        if (Files.exists(undo)) Bukkit.getScheduler().runTaskLater(this, () -> { World w = world(); if (w != null) weather(w, true); }, 100);
    }

    private World world() { return Bukkit.getWorld(getConfig().getString("world", "Spawn1")); }
    private void say(CommandSender s, String t) { s.sendMessage(ChatColor.translateAlternateColorCodes('&', "&x&0&0&A&4&F&C&lWINTER &r&7» &f" + t)); }
    private void weather(World w, boolean on) {
        boolean storm = on && getConfig().getBoolean("snowfall", true);
        w.setStorm(storm);
        w.setThundering(false);
        w.setWeatherDuration(Integer.MAX_VALUE);
        w.setThunderDuration(Integer.MAX_VALUE);
        w.setClearWeatherDuration(storm ? 0 : Integer.MAX_VALUE);
    }

    @Override public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        World w = world();
        if (w == null) { s.sendMessage(ChatColor.RED + "World not found."); return true; }
        String m = a.length == 0 ? "status" : a[0].toLowerCase();
        boolean on = Files.exists(undo);
        if (m.equals("status")) { say(s, on ? "Snow is on." : "Snow is off."); return true; }
        if (busy) { s.sendMessage(ChatColor.RED + "Still working."); return true; }
        if (m.equals("on") && !on) snow(s, w);
        else if (m.equals("off") && on) thaw(s, w);
        else s.sendMessage(ChatColor.RED + "Usage: /winter on|off");
        return true;
    }

    private static boolean carries(Block b) {
        BlockData d = b.getBlockData();
        if (d instanceof Leaves) return true;
        if (d instanceof Slab x) return x.getType() != Slab.Type.BOTTOM;
        if (d instanceof Stairs x) return x.getHalf() == Bisected.Half.TOP;
        return b.getType().isOccluding() && d.getLightEmission() == 0;
    }
    private static boolean natural(Material m) {
        String n = m.name();
        return n.endsWith("GRASS_BLOCK") || n.endsWith("LEAVES") || n.contains("DIRT") || n.equals("PODZOL") || n.contains("MOSS") || n.endsWith("STONE") || n.equals("ANDESITE") || n.equals("GRAVEL") || n.equals("SNOW_BLOCK") || n.equals("TUFF");
    }

    /** setBiome does nothing in unloaded chunks */
    private void hold(World w, boolean on) {
        for (int x = getConfig().getInt("min-x") >> 4; x <= getConfig().getInt("max-x") >> 4; x++) for (int z = getConfig().getInt("min-z") >> 4; z <= getConfig().getInt("max-z") >> 4; z++) if (on) w.addPluginChunkTicket(x, z, this); else w.removePluginChunkTicket(x, z, this);
    }

    private void snow(CommandSender s, World w) {
        busy = true;
        hold(w, true);
        int x0 = getConfig().getInt("min-x"), x1 = getConfig().getInt("max-x"), z0 = getConfig().getInt("min-z"), z1 = getConfig().getInt("max-z");
        SimplexNoiseGenerator noise = new SimplexNoiseGenerator(24122026L);
        List<String> log = new ArrayList<>();
        List<Runnable> set = new ArrayList<>();
        new BukkitRunnable() {
            int x = x0;
            @Override public void run() {
                for (int k = 0; k < 4 && x <= x1; k++, x++) for (int z = z0; z <= z1; z++) scan(x, z);
                if (x <= x1) return;
                cancel();
                try { Files.createDirectories(undo.getParent()); Files.write(undo, log); } catch (IOException e) { busy = false; hold(w, false); getLogger().severe("undo.txt: " + e); s.sendMessage(ChatColor.RED + "Could not write undo.txt, nothing changed."); return; }
                work(set, () -> { hold(w, false); weather(w, true); refresh(w, x0, x1, z0, z1); say(s, "Snow is on, " + set.size() + " changes."); getLogger().info("Snow is on, " + set.size() + " changes."); });
            }
            void put(Block b, BlockData to) { log.add("b " + b.getX() + " " + b.getY() + " " + b.getZ() + " " + b.getBlockData().getAsString()); set.add(() -> b.setBlockData(to, false)); }
            void scan(int x, int z) {
                if ((x & 3) == 0 && (z & 3) == 0) for (int y = w.getMinHeight(); y < w.getMaxHeight(); y += 4) {
                    int fy = y;
                    Biome old = w.getBiome(x, y, z);
                    log.add("B " + x + " " + y + " " + z + " " + old.getKey());
                    set.add(() -> w.setBiome(x, fy, z, Biome.SNOWY_PLAINS));
                }
                int top = w.getHighestBlockYAt(x, z);
                boolean leaves = false;
                for (int y = Math.min(top + 1, w.getMaxHeight() - 2); y > w.getMinHeight(); y--) {
                    Block b = w.getBlockAt(x, y, z);
                    Material m = b.getType();
                    if (SEE_THROUGH.contains(m) || SMALL_PLANTS.contains(m)) continue;
                    Block up = b.getRelative(0, 1, 0);
                    boolean free = up.getType().isAir() || SMALL_PLANTS.contains(up.getType());
                    boolean leaf = b.getBlockData() instanceof Leaves;
                    double n = noise.noise(x * .11, z * .11), r = ((x * 73856093 ^ z * 19349663 ^ y * 83492791) >>> 4) % 100 / 100.0;
                    if (free && carries(b) && !(leaves && (leaf || r > .9))) {
                        Snow layer = (Snow) Material.SNOW.createBlockData();
                        layer.setLayers(natural(m) && !leaves ? n > .45 ? 3 : n > -.1 ? 2 : 1 : 1);
                        put(up, layer);
                        if (b.getBlockData() instanceof Snowable g && !g.isSnowy()) { g.setSnowy(true); put(b, g); }
                    }
                    if (!leaf) return;
                    leaves = true;
                }
            }
        }.runTaskTimer(this, 1, 1);
    }

    private void work(List<Runnable> set, Runnable done) {
        new BukkitRunnable() {
            int i = 0;
            @Override public void run() {
                for (int k = 0; k < 6000 && i < set.size(); k++) set.get(i++).run();
                if (i >= set.size()) { cancel(); busy = false; done.run(); }
            }
        }.runTaskTimer(this, 1, 1);
    }
    /** biomes are only sent with the chunk */
    private void refresh(World w, int x0, int x1, int z0, int z1) {
        for (int x = x0 >> 4; x <= x1 >> 4; x++) for (int z = z0 >> 4; z <= z1 >> 4; z++) w.refreshChunk(x, z);
    }

    private void thaw(CommandSender s, World w) {
        List<String> log;
        try { log = Files.readAllLines(undo); } catch (IOException e) { s.sendMessage(ChatColor.RED + "Could not read undo.txt."); return; }
        busy = true;
        hold(w, true);
        List<Runnable> set = new ArrayList<>();
        for (String t : log) {
            String[] p = t.split(" ", 5);
            int x = Integer.parseInt(p[1]), y = Integer.parseInt(p[2]), z = Integer.parseInt(p[3]);
            if (p[0].equals("B")) { Biome b = Registry.BIOME.get(NamespacedKey.fromString(p[4])); if (b != null) set.add(() -> w.setBiome(x, y, z, b)); }
            else set.add(() -> {
                Block b = w.getBlockAt(x, y, z);
                BlockData old = Bukkit.createBlockData(p[4]);
                // only what is still ours: a snow layer, or the same block with snow on it
                if (b.getType() == Material.SNOW || b.getType() == old.getMaterial() || b.getType() == Material.DIRT && old.getMaterial() == Material.GRASS_BLOCK) b.setBlockData(old, false);
            });
        }
        work(set, () -> {
            hold(w, false);
            try { Files.move(undo, undo.resolveSibling("undo-" + System.currentTimeMillis() + ".txt")); } catch (IOException e) { getLogger().severe("undo.txt: " + e); }
            weather(w, false);
            refresh(w, getConfig().getInt("min-x"), getConfig().getInt("max-x"), getConfig().getInt("min-z"), getConfig().getInt("max-z"));
            say(s, "Snow is gone.");
            getLogger().info("Snow is gone.");
        });
    }

    // the snow neither melts next to lamps nor grows, water stays water
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFade(BlockFadeEvent e) { Material m = e.getBlock().getType(); if ((m == Material.SNOW || m == Material.GRASS_BLOCK && e.getBlock().getRelative(0, 1, 0).getType() == Material.SNOW) && e.getBlock().getWorld().equals(world())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onForm(BlockFormEvent e) { Material m = e.getNewState().getType(); if ((m == Material.SNOW || m == Material.ICE) && e.getBlock().getWorld().equals(world())) e.setCancelled(true); }
}
