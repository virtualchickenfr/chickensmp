package net.chickensmp.stocks;

import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** One share, "ChickenSMP": it costs $1,000 times the players online. Buy when it is quiet, sell when the server is full. */
public final class StocksPlugin extends JavaPlugin implements Listener {
    Store store;
    Market market;
    Trades trades;
    Screens screens;
    Hologram hologram;
    private int seconds;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        store = new Store(this);
        market = new Market(this);
        store.load(market);
        trades = new Trades(this);
        screens = new Screens(this);
        hologram = new Hologram(this);
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            hologram.tick(market.tick());
            if (++seconds % 60 == 0) store.save();
        }, 20L, 20L);
        Bukkit.getScheduler().runTaskLater(this, () -> OldStocks.payOut(this), 100L);
    }

    @Override
    public void onDisable() {
        if (hologram != null) hologram.remove();
        if (store != null) store.close();
    }

    String msg(String key) {
        String def = getConfig().getDefaults() == null ? null : getConfig().getDefaults().getString("messages." + key);
        return getConfig().getString("messages." + key, def == null ? key : def).replace("%prefix%", getConfig().getString("messages.prefix", ""));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(this, () -> greet(e.getPlayer()), 100L);
    }

    /** Tells a player what the shares are worth. Waits while the player is still logging in. */
    void greet(Player p) {
        if (!p.isOnline()) return;
        if (getConfig().getStringList("ignored-worlds").contains(p.getWorld().getName())) {
            Bukkit.getScheduler().runTaskLater(this, () -> greet(p), 100L);
            return;
        }
        Store.Account a = store.of(p.getUniqueId());
        if (a.oldStocks > 0) {
            p.sendMessage(Text.color(msg("old-stocks").replace("%money%", Text.money(a.oldStocks))));
            a.oldStocks = 0;
        }
        if (a.shares > 0) p.sendMessage(Text.color(msg("worth").replace("%amount%", String.valueOf(a.shares))
            .replace("%money%", Text.money(a.shares * market.price())).replace("%profit%", Text.profit(trades.payout(a.shares, market.price()) - a.paid))));
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String sub = a.length == 0 ? "" : a[0].toLowerCase(Locale.ROOT);
        boolean admin = s.hasPermission("stocks.admin");
        if (admin) switch (sub) {
            case "reload" -> {
                reloadConfig();
                s.sendMessage(Text.color(msg("reloaded")));
                return true;
            }
            case "info" -> {
                s.sendMessage(Text.color(msg("prefix") + "Price &#00FC00$" + Text.money(market.price()) + "&f, players counted &#FCE300" + market.players() + "&f/" + Bukkit.getOnlinePlayers().size()
                    + ", shares sold &#FCE300" + store.sharesOut() + "&f, record &#00FC00$" + Text.money(market.record) + (market.opensIn() > 0 ? "&f, opens in " + Text.time(market.opensIn()) : "")));
                return true;
            }
            case "open" -> {
                market.openNow();
                s.sendMessage(Text.color(msg("prefix") + "The market is open."));
                return true;
            }
            case "hologram" -> {
                boolean set = a.length > 1 && a[1].equalsIgnoreCase("set") && s instanceof Player, off = a.length > 1 && a[1].equalsIgnoreCase("remove");
                if (!set && !off) {
                    s.sendMessage(Text.color("&cUsage: /stocks hologram <set|remove>"));
                    return true;
                }
                getConfig().set("hologram.enabled", set);
                if (set) {
                    var l = ((Player) s).getLocation();
                    getConfig().set("hologram.world", l.getWorld().getName());
                    getConfig().set("hologram.x", Trades.round(l.getX()));
                    getConfig().set("hologram.y", Trades.round(l.getY()));
                    getConfig().set("hologram.z", Trades.round(l.getZ()));
                }
                saveConfig();
                s.sendMessage(Text.color(msg("prefix") + "Hologram " + (set ? "placed." : "removed.")));
                return true;
            }
            default -> { }
        }
        if (!(s instanceof Player p)) {
            s.sendMessage(Text.color("&cUsage: /stocks <info|reload|open>"));
            return true;
        }
        switch (sub) {
            case "" -> screens.main(p, false);
            case "top" -> screens.top(p);
            case "buy", "sell" -> {
                int n = amount(a.length > 1 ? a[1] : "");
                if (n < 1) p.sendMessage(Text.color(msg("usage")));
                else if (sub.equals("buy")) trades.buy(p, n, 0);
                else trades.sell(p, n, 0);
            }
            default -> p.sendMessage(Text.color(msg("usage")));
        }
        return true;
    }

    private static int amount(String s) {
        if (s.equalsIgnoreCase("all") || s.equalsIgnoreCase("max")) return Trades.ALL;
        try {
            return Math.min(1_000_000, Integer.parseInt(s));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        List<String> l = a.length == 1 ? (s.hasPermission("stocks.admin") ? List.of("buy", "sell", "top", "info", "reload", "open", "hologram") : List.of("buy", "sell", "top"))
            : a.length == 2 && a[0].equalsIgnoreCase("hologram") && s.hasPermission("stocks.admin") ? List.of("set", "remove")
            : a.length == 2 && (a[0].equalsIgnoreCase("buy") || a[0].equalsIgnoreCase("sell")) ? List.of("1", "10", "100", "all") : List.of();
        String t = a[a.length - 1].toLowerCase(Locale.ROOT);
        return l.stream().filter(x -> x.startsWith(t)).toList();
    }
}
