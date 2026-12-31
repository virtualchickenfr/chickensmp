package net.chickensmp.ordersell;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** Delivers the items of one sale to one or more orders: find the order, put the items in, confirm. One look at the screen every tick. */
final class Job {
    /** n items for one order. */
    static final class Part {
        final Book.Order order;
        final long n;
        long done;
        Part(Book.Order order, long n) { this.order = order; this.n = n; }
        long left() { return n - done; }
    }

    private enum Step { SEARCH, LIST, DELIVER, CONFIRM, RESULT, END }

    private static final int WAIT = 40, PAGES = 12;

    final Player player;
    final List<Part> parts;
    final Inventory after;
    private final ChickenOrderSell plugin;
    private final Deque<Part> todo;
    private Seller s;
    private Step step = Step.SEARCH;
    private boolean byName = true;
    private int waited, page, rev, ticks;

    /** after = menu to show again when it is done, or null */
    Job(ChickenOrderSell plugin, Player player, List<Part> parts, Inventory after) {
        this.plugin = plugin;
        this.player = player;
        this.parts = parts;
        this.after = after;
        this.todo = new ArrayDeque<>(parts);
    }

    int ticks() { return ticks; }
    boolean running() { return s != null; }

    /** True when everything is finished. */
    boolean tick() {
        ticks++;
        if (s == null) {
            s = new Seller(player);
            if (!s.start()) { s = null; plugin.log(player.getName() + ": the Order plugin does not know this player"); return true; }
        }
        Part p = todo.peek();
        if (p == null && step != Step.END) go(Step.END);
        if (++waited > WAIT) {
            plugin.log(player.getName() + ": no answer from the Order plugin at " + step);
            next();
            return false;
        }
        if (step == Step.SEARCH) {
            PluginCommand cmd = plugin.command();
            page = 0;
            go(Step.LIST);
            cmd.getExecutor().onCommand(player, cmd, "order", byName && p.order.name().length() >= 3 ? new String[] {p.order.name()} : new String[0]);
            return false;
        }
        if (step == Step.END) {
            if (waited == 1) player.closeInventory();
            else if (s.screen().id() >= 0) player.closeInventory();
            else if (waited > 2) { stop(); return true; }
            return false;
        }
        // after a delivery the empty delivery menu comes back, or the list when the order is full
        if (step == Step.RESULT) {
            Seller.Screen now = s.screen();
            if (now.size() > 0 && now.size() != plugin.confirmSize() || now.id() < 0 && waited > 6) done(p, now);
            return false;
        }
        if (s.rev() == rev) return false;
        Seller.Screen now = s.screen();
        switch (step) {
            case LIST -> {
                if (now.size() != plugin.listSize()) return false;
                int slot = Book.slot(now, p.order, plugin.book());
                int next = plugin.nextPage(now);
                if (slot >= 0) { go(Step.DELIVER); s.click(slot); }
                else if (slot == -1 && next >= 0 && page++ < PAGES) { waited = 0; rev = now.rev(); s.click(next); }
                else miss(p);
            }
            case DELIVER -> {
                if (now.size() != plugin.deliverSize() || !now.empty()) return false;
                Inventory top = player.getOpenInventory().getTopInventory();
                if (top.getSize() != plugin.deliverSize() || !top.isEmpty()) return false;
                go(Step.CONFIRM);
                Material m = p.order.item();
                for (int i = 0; i < top.getSize() && p.left() > 0; i++) {
                    int n = (int) Math.min(m.getMaxStackSize(), p.left());
                    top.setItem(i, new ItemStack(m, n));
                    p.done += n; // from now on it is in the hands of the Order plugin
                }
                player.closeInventory();
            }
            case CONFIRM -> {
                if (now.size() != plugin.confirmSize() || now.at(plugin.confirmSlot()) == null || now.at(plugin.confirmSlot()).isEmpty()) return false;
                go(Step.RESULT);
                s.click(plugin.confirmSlot());
            }
            default -> { }
        }
        return false;
    }

    /** One round is delivered. */
    private void done(Part p, Seller.Screen now) {
        if (p.left() <= 0) { next(); return; }
        byName = true;
        go(now.size() == plugin.deliverSize() ? Step.DELIVER : Step.SEARCH);
        if (step == Step.DELIVER) rev--; // the menu is already there
    }

    private void go(Step to) { step = to; waited = 0; rev = s.rev(); }

    private void next() {
        todo.poll();
        byName = true;
        go(todo.isEmpty() ? Step.END : Step.SEARCH);
    }

    /** Not found under the name of the buyer: look through all orders once, then leave it. */
    private void miss(Part p) {
        if (byName) { byName = false; go(Step.SEARCH); return; }
        plugin.log("order " + p.order.id() + " of " + p.order.name() + " not found in the menu");
        next();
    }

    /** End it now; what the Order plugin already has is its business (it gives items back when a player leaves). */
    void stop() {
        if (s != null) s.stop();
        s = null;
        todo.clear();
    }
}
