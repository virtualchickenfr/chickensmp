package net.chickensmp.dungeons;

import java.util.Locale;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.Event;
import org.bukkit.persistence.PersistentDataType;

/** Keeps the dungeon world untouched and wires players, mobs and bosses to their run. */
final class Guard implements Listener {
    private final Dungeons pl;

    Guard(Dungeons pl) {
        this.pl = pl;
    }

    private boolean ours(World w) {
        return w != null && w == pl.world;
    }

    private boolean builder(Player p) {
        return p != null && p.hasPermission("chickensmp.dungeons.build") && !pl.runOf.containsKey(p.getUniqueId());
    }

    private Run runOf(Entity e) {
        Integer id = e.getPersistentDataContainer().get(pl.keyRun, PersistentDataType.INTEGER);
        return id == null ? null : pl.runById(id);
    }

    // ------------------------------------------------------------ world protection

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onBreak(BlockBreakEvent e) {
        if (ours(e.getBlock().getWorld()) && !builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onPlace(BlockPlaceEvent e) {
        if (ours(e.getBlock().getWorld()) && !builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onBucket(PlayerBucketEmptyEvent e) {
        if (ours(e.getBlock().getWorld()) && !builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onBucket(PlayerBucketFillEvent e) {
        if (ours(e.getBlock().getWorld()) && !builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        if (ours(e.getLocation().getWorld())) e.blockList().clear();
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(BlockExplodeEvent e) {
        if (ours(e.getBlock().getWorld())) e.blockList().clear();
    }

    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent e) {
        if (ours(e.getBlock().getWorld())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent e) {
        if (ours(e.getBlock().getWorld()) && e.getCause() != BlockIgniteEvent.IgniteCause.FLINT_AND_STEEL) e.setCancelled(true);
        else if (ours(e.getBlock().getWorld()) && !builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent e) {
        if (ours(e.getBlock().getWorld())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFade(BlockFadeEvent e) {
        if (ours(e.getBlock().getWorld())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onForm(BlockFormEvent e) {
        if (ours(e.getBlock().getWorld())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpread(BlockSpreadEvent e) {
        if (ours(e.getBlock().getWorld())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent e) {
        if (ours(e.getBlock().getWorld())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHanging(HangingBreakEvent e) {
        if (ours(e.getEntity().getWorld())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent e) {
        Block b = e.getClickedBlock();
        Player p = e.getPlayer();
        if (b == null || !ours(b.getWorld()) || builder(p)) return;
        if (e.getAction() == Action.PHYSICAL) {
            e.setCancelled(true);
            return;
        }
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        e.setUseInteractedBlock(Event.Result.DENY);
        Material m = b.getType();
        if (m == Material.CHEST || m == Material.TRAPPED_CHEST) {
            e.setCancelled(true);
            if (e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
            Run r = pl.runOf.get(p.getUniqueId());
            if (r != null && r.contains(b.getLocation())) r.openChest(p, b);
        } else if (m == Material.BARREL || m.name().endsWith("SHULKER_BOX") || m == Material.CAMPFIRE || m == Material.SOUL_CAMPFIRE) {
            e.setCancelled(true);
        }
    }

    // ------------------------------------------------------------ item use (pearls and wind charges only during a run, nothing at all in the hall)

    private static final java.util.Set<Material> NO_USE = java.util.EnumSet.of(Material.CHORUS_FRUIT,
        Material.FIREWORK_ROCKET, Material.ENDER_EYE, Material.ELYTRA);
    private static final java.util.Set<Material> RUN_ONLY = java.util.EnumSet.of(Material.ENDER_PEARL, Material.WIND_CHARGE);
    private final java.util.Map<java.util.UUID, Long> warned = new java.util.HashMap<>();

    private boolean hall(Player p) {
        return pl.lobby != null && pl.lobby.inHall(p.getLocation());
    }

    private void noUse(Player p) {
        long now = System.currentTimeMillis();
        Long w = warned.get(p.getUniqueId());
        if (w != null && now - w < 1500) return;
        warned.put(p.getUniqueId(), now);
        Txt.bar(p, Txt.RED + "✖ &fYou can't use that here.");
    }

    private boolean blocked(Player p, org.bukkit.inventory.ItemStack it) {
        if (!ours(p.getWorld()) || builder(p)) return false;
        if (hall(p)) return it != null && !it.getType().isAir();
        if (it != null && RUN_ONLY.contains(it.getType()) && !pl.runOf.containsKey(p.getUniqueId())) return true;
        return it != null && NO_USE.contains(it.getType());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!blocked(e.getPlayer(), e.getItem())) return;
        e.setUseItemInHand(Event.Result.DENY);
        if (e.getAction() == Action.RIGHT_CLICK_AIR) e.setCancelled(true);
        noUse(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onConsume(org.bukkit.event.player.PlayerItemConsumeEvent e) {
        if (!blocked(e.getPlayer(), e.getItem())) return;
        e.setCancelled(true);
        noUse(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onLaunch(org.bukkit.event.entity.ProjectileLaunchEvent e) {
        if (!(e.getEntity().getShooter() instanceof Player p) || !ours(p.getWorld()) || builder(p)) return;
        boolean thrown = e.getEntity() instanceof org.bukkit.entity.EnderPearl || e.getEntity() instanceof org.bukkit.entity.WindCharge;
        boolean bad = e.getEntity() instanceof org.bukkit.entity.Firework || thrown && !pl.runOf.containsKey(p.getUniqueId());
        if (bad || hall(p)) {
            e.setCancelled(true);
            noUse(p);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPearlTp(PlayerTeleportEvent e) {
        PlayerTeleportEvent.TeleportCause c = e.getCause();
        if (c != PlayerTeleportEvent.TeleportCause.ENDER_PEARL && c != PlayerTeleportEvent.TeleportCause.CONSUMABLE_EFFECT) return;
        if (!ours(e.getFrom().getWorld()) || builder(e.getPlayer())) return;
        Player p = e.getPlayer();
        if (c == PlayerTeleportEvent.TeleportCause.ENDER_PEARL) {
            // inside the own run, but not past the closed gate, into another run or out of the dungeon
            Run r = pl.runOf.get(p.getUniqueId());
            if (r != null && !hall(p) && r.canStand(e.getTo())) return;
            e.setCancelled(true);
            for (org.bukkit.inventory.ItemStack rest : p.getInventory().addItem(new org.bukkit.inventory.ItemStack(Material.ENDER_PEARL)).values()) p.getWorld().dropItem(p.getLocation(), rest);
            Txt.bar(p, Txt.RED + "✖ &fThe pearl can't take you there.");
            return;
        }
        e.setCancelled(true);
        noUse(p);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onGlide(org.bukkit.event.entity.EntityToggleGlideEvent e) {
        if (e.isGliding() && e.getEntity() instanceof Player p && ours(p.getWorld()) && !builder(p)) {
            e.setCancelled(true);
            noUse(p);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (ours(e.getRightClicked().getWorld()) && e.getRightClicked() instanceof org.bukkit.entity.Display) e.setCancelled(true);
    }

    // ------------------------------------------------------------ menus + loot

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (e.getInventory().getHolder() instanceof Menus.Holder h) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player p && e.getClickedInventory() == e.getView().getTopInventory()) pl.menus.click(p, h, e.getRawSlot());
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Menus.Holder) e.setCancelled(true);
    }

    // ------------------------------------------------------------ mobs

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSpawn(CreatureSpawnEvent e) {
        if (!ours(e.getLocation().getWorld())) return;
        if (pl.spawning) e.setCancelled(false);
        else if (e.getSpawnReason() != CreatureSpawnEvent.SpawnReason.COMMAND) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onDamageBy(EntityDamageByEntityEvent e) {
        if (!ours(e.getEntity().getWorld())) return;
        Entity src = e.getDamager();
        if (src instanceof Projectile pr && pr.getShooter() instanceof Entity sh) src = sh;
        if (e.getEntity() instanceof Player && src instanceof Player && src != e.getEntity()) {
            e.setCancelled(true);
            return;
        }
        if (!(e.getEntity() instanceof Player)) {
            if (e.getEntity().getPersistentDataContainer().has(pl.keyBoss, PersistentDataType.BYTE)) {
                Run r = runOf(e.getEntity());
                if (r != null && r.boss != null) r.boss.hurtFlash();
            }
            return;
        }
        if (src.getPersistentDataContainer().has(pl.keyBoss, PersistentDataType.BYTE)) {
            Run r = runOf(src);
            if (r != null && r.boss != null) r.boss.swing();
        }
        Double mult = src.getPersistentDataContainer().get(pl.keyMult, PersistentDataType.DOUBLE);
        EntityDamageEvent.DamageCause c = e.getCause();
        if (mult != null && (c == EntityDamageEvent.DamageCause.ENTITY_ATTACK || c == EntityDamageEvent.DamageCause.PROJECTILE
            || c == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK || c == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION))
            e.setDamage(e.getDamage() * mult);
    }

    /** Bosses never get health back (owner: "the end boss must not regenerate"): no potions, no effects, nothing. */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBossHeal(org.bukkit.event.entity.EntityRegainHealthEvent e) {
        if (e.getEntity().getPersistentDataContainer().has(pl.keyBoss, PersistentDataType.BYTE)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent e) {
        if (!ours(e.getEntity().getWorld())) return;
        Entity en = e.getEntity();
        if (en.getPersistentDataContainer().has(pl.keyBoss, PersistentDataType.BYTE)) {
            switch (e.getCause()) {
                case FALL, SUFFOCATION, DROWNING, LAVA, FIRE, FIRE_TICK, HOT_FLOOR, FREEZE, CRAMMING, ENTITY_EXPLOSION, BLOCK_EXPLOSION -> {
                    e.setCancelled(true);
                    return;
                }
                default -> {
                }
            }
            Run r = runOf(en);
            if (r != null && r.boss != null) e.setDamage(e.getDamage() * r.boss.dmgScale * r.boss.shieldFactor());
        } else if (en.getPersistentDataContainer().has(pl.keyRun, PersistentDataType.INTEGER) && e.getCause() == EntityDamageEvent.DamageCause.SUFFOCATION) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onShoot(org.bukkit.event.entity.EntityShootBowEvent e) {
        if (!ours(e.getEntity().getWorld()) || !e.getEntity().getPersistentDataContainer().has(pl.keyBoss, PersistentDataType.BYTE)) return;
        Run r = runOf(e.getEntity());
        if (r != null && r.boss != null) r.boss.swing();
    }

    /** Ice crystals (Interaction entities) of a boss fight can be smashed. */
    @EventHandler(priority = EventPriority.LOW)
    public void onCrystal(io.papermc.paper.event.player.PrePlayerAttackEntityEvent e) {
        Entity en = e.getAttacked();
        if (!(en instanceof org.bukkit.entity.Interaction || en instanceof org.bukkit.entity.EnderCrystal) || !ours(en.getWorld())) return;
        Run r = runOf(en);
        if (r != null && r.boss != null && r.boss.crystalHit(en, e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        if (e instanceof PlayerDeathEvent) return;
        Entity en = e.getEntity();
        if (!ours(en.getWorld())) return;
        Run r = runOf(en);
        if (r == null) return;
        e.getDrops().clear();
        e.setDroppedExp(Math.min(e.getDroppedExp(), 6));
        if (en.getPersistentDataContainer().has(pl.keyBoss, PersistentDataType.BYTE)) {
            e.setDroppedExp(200);
            Bukkit.getScheduler().runTask(pl, r::bossDied);
        }
    }

    // ------------------------------------------------------------ players

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent e) {
        Player p = e.getPlayer();
        Run r = pl.runOf.get(p.getUniqueId());
        if (r == null || !ours(p.getWorld())) return;
        e.setKeepInventory(true);
        e.getDrops().clear();
        e.setKeepLevel(true);
        e.setDroppedExp(0);
        if (r.died(p)) pl.outPending.add(p.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        UUID u = p.getUniqueId();
        if (pl.outPending.remove(u)) {
            Location back = pl.store.getReturn(u);
            if (back == null) back = Bukkit.getWorlds().get(0).getSpawnLocation();
            e.setRespawnLocation(back);
            Bukkit.getScheduler().runTaskLater(pl, () -> pl.store.clearReturn(u), 2L);
            return;
        }
        Run r = pl.runOf.get(u);
        if (r != null && r.checkpoint != null) {
            pl.allowTeleport(u);
            e.setRespawnLocation(r.checkpoint);
            Bukkit.getScheduler().runTaskLater(pl, () -> {
                p.showBossBar(r.bar);
                if (r.boss != null && r.state == Run.State.BOSS) {
                    p.hideBossBar(r.bar);
                    r.boss.show(p);
                }
            }, 2L);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        Player qp = e.getPlayer();
        // the dungeon world is recreated at every start: never let anyone log out inside it
        if (ours(qp.getWorld()) && !qp.isDead()) {
            Location back = pl.store.getReturn(u);
            Location to = back != null && back.getWorld() != null && back.getWorld() != pl.world ? back
                : pl.lobby != null ? pl.lobby.outside() : Bukkit.getWorlds().get(0).getSpawnLocation();
            pl.allowTeleport(u);
            try {
                qp.teleport(to);
            } catch (Exception ignored) {
            }
        }
        Run r = pl.runOf.get(u);
        if (r != null) r.remove(u, false, null);
        pl.parties.clearInvites(u);
        if (pl.parties.of(u) != null) pl.leaveParty(e.getPlayer(), true);
        pl.outPending.remove(u);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        UUID u = p.getUniqueId();
        if (pl.runOf.containsKey(u)) return;
        if (!ours(p.getWorld()) && !pl.store.hasReturn(u)) return;
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline() || pl.runOf.containsKey(u)) return;
            Location back = pl.store.getReturn(u);
            if (ours(p.getWorld())) {
                boolean hall = back == null && pl.lobby != null;
                if (hall) {
                    pl.lobby.toHall(p, false);
                    return;
                }
                if (back == null) back = Bukkit.getWorlds().get(0).getSpawnLocation();
                pl.allowTeleport(u);
                Location to = back;
                p.teleportAsync(to).thenAccept(ok -> {
                    if (ok) {
                        pl.store.clearReturn(u);
                        Txt.msg(p, "&fYour dungeon run ended while you were away - you were sent back.");
                    }
                });
            } else pl.store.clearReturn(u);
        }, 10L);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onTeleport(PlayerTeleportEvent e) {
        Player p = e.getPlayer();
        UUID u = p.getUniqueId();
        Location to = e.getTo();
        boolean fromOurs = ours(e.getFrom().getWorld()), toOurs = to != null && ours(to.getWorld());
        boolean ticket = pl.teleportAllowed(u);
        boolean allowed = ticket || p.hasPermission("chickensmp.dungeons.admin");
        if (ticket) pl.allowTp.remove(u);
        Run r = pl.runOf.get(u);
        if (toOurs && !fromOurs && !allowed) {
            e.setCancelled(true);
            Txt.msg(p, Txt.RED + "You can only enter dungeons with /dungeon.");
            return;
        }
        if (toOurs && fromOurs && r != null && !r.contains(to) && !allowed) {
            e.setCancelled(true);
            return;
        }
        if (fromOurs && !toOurs && r != null && !ticket) {
            // left the dungeon some other way (e.g. staff /tp): he is out of the run
            Bukkit.getScheduler().runTask(pl, () -> {
                r.remove(u, false, "&fYou left the dungeon.");
                pl.store.clearReturn(u);
            });
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (!pl.runOf.containsKey(p.getUniqueId()) || p.hasPermission("chickensmp.dungeons.admin")) return;
        String label = e.getMessage().substring(1).split(" ")[0].toLowerCase(Locale.ROOT);
        int colon = label.indexOf(':');
        if (colon >= 0) label = label.substring(colon + 1);
        if (pl.cfg.allowedCommands.contains(label)) return;
        e.setCancelled(true);
        Txt.msg(p, Txt.RED + "You can't use that in a dungeon. " + "&fLeave with " + Txt.YELLOW + "/dungeon leave&f.");
    }
}
