package net.chickensmp.borderfix;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import io.papermc.paper.event.world.border.WorldBorderBoundsChangeEvent;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.WorldBorder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class BorderFix extends JavaPlugin implements Listener {
   private static final String H = "chickensmp_borderfix";
   private final Map<UUID, Deque<String>> seen = new ConcurrentHashMap<>();
   private final Set<UUID> off = ConcurrentHashMap.newKeySet();
   private final Map<UUID, Integer> fixes = new ConcurrentHashMap<>();
   private final Map<UUID, Boolean> hidden = new ConcurrentHashMap<>();
   static final double SHOW = 300.0;
   static final double HIDE = 400.0;
   static final double MIN_SIZE = 5000.0;
   private static final Set<String> GUARDED = Set.of("world", "world_nether", "world_the_end", "spawn1", "afk");
   private long unlockedUntil;

   static double edge(double var0, double var2, double var4, double var6, double var8) {
      return var8 / 2.0 - Math.max(Math.abs(var0 - var4), Math.abs(var2 - var6));
   }

   static boolean hide(double var0, boolean var2) {
      return var0 > (var2 ? 300.0 : 400.0);
   }

   static boolean blocked(String var0, double var1, double var3) {
      return GUARDED.contains(var0.toLowerCase(Locale.ROOT)) && var3 < 5000.0 && var3 < var1;
   }

   private boolean wantHidden(Player var1) {
      if (event(var1)) {
         return false;
      } else if (this.off.contains(var1.getUniqueId())) {
         return true;
      } else {
         WorldBorder var2 = var1.getWorld().getWorldBorder();
         Location var3 = var1.getLocation();
         return hide(
            edge(var3.getX(), var3.getZ(), var2.getCenter().getX(), var2.getCenter().getZ(), var2.getSize()),
            this.hidden.getOrDefault(var1.getUniqueId(), false)
         );
      }
   }

   private void tick() {
      for (Player var2 : Bukkit.getOnlinePlayers()) {
         Boolean var3 = this.hidden.get(var2.getUniqueId());
         if (var3 != null && var3 != this.wantHidden(var2)) {
            this.send(var2);
         }
      }
   }

   private Path file() {
      return this.getDataFolder().toPath().resolve("off.txt");
   }

   private void load() {
      try {
         if (Files.exists(this.file())) {
            for (String var2 : Files.readAllLines(this.file())) {
               if (!var2.isBlank()) {
                  try {
                     this.off.add(UUID.fromString(var2.trim()));
                  } catch (IllegalArgumentException var4) {
                  }
               }
            }
         }
      } catch (IOException var5) {
         this.getLogger().warning("off.txt: " + var5);
      }
   }

   private void save() {
      try {
         Files.createDirectories(this.getDataFolder().toPath());
         Files.write(this.file(), this.off.stream().map(UUID::toString).sorted().toList());
      } catch (IOException var2) {
         this.getLogger().warning("off.txt: " + var2);
      }
   }

   public void onEnable() {
      this.load();
      this.getServer().getPluginManager().registerEvents(this, this);

      for (Player var2 : Bukkit.getOnlinePlayers()) {
         this.hook(var2);
         this.send(var2);
      }

      Bukkit.getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
      this.getLogger().info("BorderFix active, display off for " + this.off.size() + " player(s)");
   }

   public void onDisable() {
      for (Player var2 : Bukkit.getOnlinePlayers()) {
         this.unhook(var2);
         if (this.hidden.getOrDefault(var2.getUniqueId(), false)) {
            var2.setWorldBorder(null);
         }
      }
   }

   private static Object field(Object var0, String var1) throws Exception {
      for (Class var2 = var0.getClass(); var2 != null; var2 = var2.getSuperclass()) {
         try {
            Field var3 = var2.getDeclaredField(var1);
            var3.setAccessible(true);
            return var3.get(var0);
         } catch (NoSuchFieldException var4) {
         }
      }

      throw new NoSuchFieldException(var1);
   }

   private static Channel channel(Player var0) throws Exception {
      Object var1 = var0.getClass().getMethod("getHandle").invoke(var0);
      return (Channel)field(field(field(var1, "connection"), "connection"), "channel");
   }

   private void hook(Player var1) {
      try {
         ChannelPipeline var2 = channel(var1).pipeline();
         if (var2.get("chickensmp_borderfix") == null && var2.get("packet_handler") != null) {
            var2.addBefore("packet_handler", "chickensmp_borderfix", new BorderFix.Tap(var1.getUniqueId()));
         }
      } catch (Throwable var3) {
         this.getLogger().warning("No packet view for " + var1.getName() + ": " + var3);
      }
   }

   private void unhook(Player var1) {
      try {
         ChannelPipeline var2 = channel(var1).pipeline();
         if (var2.get("chickensmp_borderfix") != null) {
            var2.remove("chickensmp_borderfix");
         }
      } catch (Throwable var3) {
      }
   }

   private void record(UUID var1, Object var2) throws Exception {
      StringBuilder var3 = new StringBuilder(LocalTime.now().withNano(0).toString())
         .append(' ')
         .append(var2.getClass().getSimpleName().replace("Clientbound", "").replace("Packet", ""));
      boolean var4 = false;

      for (Field var8 : var2.getClass().getDeclaredFields()) {
         if (!Modifier.isStatic(var8.getModifiers())) {
            var8.setAccessible(true);
            Object var9 = var8.get(var2);
            var3.append(' ').append(var8.getName()).append('=').append(var9);
            if (var8.getName().toLowerCase(Locale.ROOT).contains("size")
               && !var8.getName().toLowerCase(Locale.ROOT).contains("max")
               && var9 instanceof Double var10
               && var10 < 20000.0) {
               var4 = true;
            }
         }
      }

      Deque var13 = this.seen.computeIfAbsent(var1, var0 -> new ArrayDeque<>());
      synchronized (var13) {
         var13.addLast(var3.toString());

         while (var13.size() > 14) {
            var13.removeFirst();
         }
      }

      if (this.isEnabled() && var2.getClass().getSimpleName().contains("InitializeBorder")) {
         for (long var18 : new long[]{2L, 20L}) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
               Player var2x = Bukkit.getPlayer(var1);
               if (var2x != null && this.wantHidden(var2x)) {
                  this.send(var2x);
               }
            }, var18);
         }
      }

      if (var4 && this.isEnabled()) {
         String var15 = var3.toString();
         Bukkit.getScheduler().runTaskLater(this, () -> {
            Player var3x = Bukkit.getPlayer(var1);
            if (var3x != null && !event(var3x) && !(var3x.getWorld().getWorldBorder().getSize() < 20000.0)) {
               int var4x = this.fixes.merge(var1, 1, Integer::sum);
               if (var4x <= 5) {
                  this.getLogger().warning("Wrong border sent to " + var3x.getName() + " in " + var3x.getWorld().getName() + ": " + var15);
               }

               if (var4x <= 50) {
                  this.send(var3x);
               }
            }
         }, 10L);
      }
   }

   private static boolean event(Player var0) {
      return var0.getWorld().getName().startsWith("chickensmp_event_");
   }

   private void send(Player var1) {
      if (!event(var1)) {
         boolean var2 = this.wantHidden(var1);
         this.hidden.put(var1.getUniqueId(), var2);
         if (var2) {
            WorldBorder var3 = Bukkit.createWorldBorder();
            var3.setCenter(0.0, 0.0);
            var3.setSize(5.999997E7F);
            var3.setWarningDistance(0);
            var1.setWorldBorder(var3);
         } else {
            var1.setWorldBorder(null);
         }
      }
   }

   private void later(Player var1) {
      UUID var2 = var1.getUniqueId();

      for (long var6 : new long[]{20L, 100L}) {
         Bukkit.getScheduler().runTaskLater(this, () -> {
            Player var2x = Bukkit.getPlayer(var2);
            if (var2x != null) {
               this.send(var2x);
            }
         }, var6);
      }
   }

   @EventHandler(
      priority = EventPriority.LOWEST
   )
   public void join(PlayerJoinEvent var1) {
      this.hook(var1.getPlayer());
      this.later(var1.getPlayer());
   }

   @EventHandler
   public void world(PlayerChangedWorldEvent var1) {
      if (event(var1.getPlayer())) {
         this.hidden.remove(var1.getPlayer().getUniqueId());
         var1.getPlayer().setWorldBorder(null);
      } else {
         this.later(var1.getPlayer());
      }
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      UUID var2 = var1.getPlayer().getUniqueId();
      this.seen.remove(var2);
      this.fixes.remove(var2);
      this.hidden.remove(var2);
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void resize(WorldBorderBoundsChangeEvent var1) {
      if (System.currentTimeMillis() >= this.unlockedUntil && blocked(var1.getWorld().getName(), var1.getOldSize(), var1.getNewSize())) {
         var1.setCancelled(true);
         String var2 = "World border of "
            + var1.getWorld().getName()
            + " NOT changed to "
            + var1.getNewSize()
            + ": smaller than 5000. Allow it for 60 seconds with /borderfix unlock";
         this.getLogger().warning(var2);

         for (Player var4 : Bukkit.getOnlinePlayers()) {
            if (var4.hasPermission("chickensmp.borderfix")) {
               var4.sendMessage("§c" + var2);
            }
         }
      }
   }

   public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
      if (var4.length < 1) {
         return false;
      } else if (var4.length == 1 && var4[0].equalsIgnoreCase("unlock")) {
         this.unlockedUntil = System.currentTimeMillis() + 60000L;
         var1.sendMessage("Small world borders are allowed for 60 seconds");
         return true;
      } else {
         Player var5 = Bukkit.getPlayerExact(var4[0]);
         if (var5 == null) {
            var1.sendMessage("Player not online");
            return true;
         } else {
            String var6 = var4.length > 1 ? var4[1].toLowerCase(Locale.ROOT) : "info";
            if (var6.equals("off")) {
               this.off.add(var5.getUniqueId());
               this.save();
               this.send(var5);
               var1.sendMessage("Border display off for " + var5.getName());
               return true;
            } else if (var6.equals("on")) {
               this.off.remove(var5.getUniqueId());
               this.save();
               this.send(var5);
               var1.sendMessage("Border display normal for " + var5.getName());
               return true;
            } else {
               WorldBorder var7 = var5.getWorld().getWorldBorder();
               Location var8 = var5.getLocation();
               var1.sendMessage(
                  "BF "
                     + var5.getName()
                     + " client="
                     + var5.getClientBrandName()
                     + " world="
                     + var5.getWorld().getName()
                     + " pos="
                     + var8.getBlockX()
                     + "/"
                     + var8.getBlockY()
                     + "/"
                     + var8.getBlockZ()
                     + " server: center="
                     + var7.getCenter().getX()
                     + "/"
                     + var7.getCenter().getZ()
                     + " size="
                     + var7.getSize()
                     + " own-border="
                     + (var5.getWorldBorder() != null)
                     + " hidden="
                     + this.hidden.get(var5.getUniqueId())
                     + " fixes="
                     + this.fixes.getOrDefault(var5.getUniqueId(), 0)
               );
               Deque var9 = this.seen.get(var5.getUniqueId());
               if (var9 == null) {
                  var1.sendMessage("BF no border packets seen");
               } else {
                  synchronized (var9) {
                     for (String var12 : var9) {
                        var1.sendMessage("BF " + var12);
                     }
                  }
               }

               return true;
            }
         }
      }
   }

   private final class Tap extends ChannelOutboundHandlerAdapter {
      private final UUID id;

      Tap(UUID nullx) {
         this.id = nullx;
      }

      public void write(ChannelHandlerContext var1, Object var2, ChannelPromise var3) throws Exception {
         try {
            if (var2 != null && var2.getClass().getSimpleName().contains("Border")) {
               BorderFix.this.record(this.id, var2);
            }
         } catch (Throwable var5) {
         }

         super.write(var1, var2, var3);
      }
   }
}
