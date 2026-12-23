package net.chickensmp.stocks;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.ShadowColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** The screens of /stocks (dialogs). Bedrock players get the same content as plain text, they have no resource pack. */
final class Screens {
    private static final int W = 320, BARS = 24, BOX = 104;
    // pictures of the font chickensmp:stocks, the wide ones are two halves
    private static final char SMALL_BOX = '\uE400', CHART = '\uE402', PANEL = '\uE404', ROW = '\uE406', HEAD = '\uE408', CROWN = '\uE252', NO_BAR = '\uE3C1';
    private static final int BAR_GREEN = 0xE300, BAR_RED = 0xE340;
    private static final ClickCallback.Options CLICKS = ClickCallback.Options.builder().uses(-1).lifetime(Duration.ofMinutes(15)).build();
    private final StocksPlugin pl;

    Screens(StocksPlugin pl) { this.pl = pl; }

    private static boolean bedrock(Player p) { return p.getUniqueId().getMostSignificantBits() == 0; }

    // ------------------------------------------------------------ the share

    void main(Player p, boolean day) {
        Market m = pl.market;
        Trades t = pl.trades;
        Store.Account a = pl.store.of(p.getUniqueId());
        double price = m.price(), worth = a.shares * price, profit = a.shares == 0 ? 0 : t.payout(a.shares, price) - a.paid;
        List<Double> bars = m.bars(BARS, day ? 12 : 1);
        double low = bars.stream().mapToDouble(d -> d).min().orElse(price), high = bars.stream().mapToDouble(d -> d).max().orElse(price);
        String per = "$" + Text.money(pl.getConfig().getDouble("price-per-player", 1000));
        String status = m.opensIn() > 0 ? Text.RED + "Opens in " + Text.time(m.opensIn()) : Text.GREEN + "Market open";
        String range = day ? "Last 24 hours" : "Last 2 hours", change = Text.percent(bars.getFirst(), price);
        long held = a.shares == 0 ? 0 : a.heldUntil - System.currentTimeMillis();
        String note = held > 0 ? Text.RED + "You can sell in " + Text.time(held) : "&7Profit so far " + Text.profit(a.earned);
        String money = "$" + Text.money(t.balance(p));

        List<DialogBody> body = new ArrayList<>();
        if (bedrock(p)) {
            body.add(DialogBody.plainMessage(Text.color("&fPrice " + Text.GREEN + "$" + Text.money(price) + " &7" + range + " " + change + "\n&fPlayers online " + Text.YELLOW + m.players() + "\n" + status
                + "\n&7" + per + " per player online. Buy when it is quiet, sell when the server is full.\n\n&fYour shares " + Text.YELLOW + a.shares + "&7/" + t.max() + "\n&fWorth " + Text.GREEN + "$" + Text.money(worth)
                + "\n&fProfit " + Text.profit(profit) + "\n&fMoney " + money + "\n" + note), 300));
        } else {
            // one single text, so there are no gaps between the panels
            List<Line> l = new ArrayList<>();
            l.add(new Line().cell("&7" + per + " per player online. Buy low, sell high.", W, 0, 0));
            l.add(new Line().art(SMALL_BOX, BOX + 1).pad(3).art(SMALL_BOX, BOX + 1).pad(3).art(SMALL_BOX, BOX + 1).fill(W));
            l.add(boxes("&7Price", "&7Players online", status));
            l.add(boxes("&f&l$" + Text.money(price) + "&r " + change, Text.YELLOW + "&l" + m.players(), "&7Fee &f" + trim(pl.getConfig().getDouble("fee-percent", 1.5)) + "%"));
            l.add(blank());
            l.add(chart(bars, high));
            for (int i = 0; i < 6; i++) l.add(blank());
            l.add(new Line().cell("&7" + range, 120, -1, 4).cell("&7Low &f$" + Text.money(low) + "   &7High &f$" + Text.money(high), W - 120, 1, 4));
            l.add(wide(PANEL));
            l.add(row(10, "&7Your shares &f&l" + a.shares + "&r&7/" + t.max(), "&7Worth " + Text.GREEN + "$" + Text.money(worth)));
            l.add(row(10, "&7Paid &f$" + Text.money(a.paid), "&7Profit " + Text.profit(profit)));
            l.add(row(10, note, "&7Money &f" + money));
            body.add(block(l.toArray(Line[]::new)));
        }

        int can = t.affordable(p), max = t.max();
        List<ActionButton> b = new ArrayList<>();
        for (int n : new int[] {1, 10, 50}) b.add(button(Text.GREEN + "Buy " + n, "&7Costs &f$" + Text.money(t.cost(n, price)), 80, q -> { pl.trades.buy(q, n, price); main(q, day); }));
        b.add(button(Text.GREEN + "Buy max", can > 0 ? "&7Buy &f" + can + " &7for &f$" + Text.money(t.cost(can, price)) : "&7You can't buy more right now", 80, q -> { pl.trades.buy(q, Trades.ALL, price); main(q, day); }));
        for (int n : new int[] {1, 10, 50}) b.add(button(Text.RED + "Sell " + n, "&7You get &f$" + Text.money(t.payout(n, price)), 80, q -> { pl.trades.sell(q, n, price); main(q, day); }));
        b.add(button(Text.RED + "Sell all", "&7You get &f$" + Text.money(t.payout(a.shares, price)), 80, q -> { pl.trades.sell(q, Trades.ALL, price); main(q, day); }));
        b.add(slider(Text.GREEN + "Buy amount", "&7Buys the amount of the slider", (q, n) -> { pl.trades.buy(q, n, price); main(q, day); }));
        b.add(slider(Text.RED + "Sell amount", "&7Sells the amount of the slider", (q, n) -> { pl.trades.sell(q, n, price); main(q, day); }));
        b.add(button(day ? "&fLast 2 hours" : "&fLast 24 hours", "&7Changes the chart", 80, q -> main(q, !day)));
        b.add(button(Text.YELLOW + "Top traders", "&7Who owns the most shares", 80, this::top));
        List<DialogInput> in = List.of(DialogInput.numberRange("amount", Text.color("&fAmount"), 1f, max).step(1f).initial((float) Math.min(max, Math.max(1, a.shares))).width(300).labelFormat("%s: %s").build());
        show(p, Text.BLUE + "&lCHICKENSMP STOCK", body, in, b, button("&fClose", null, 200, q -> { }), 4);
    }

    private static Line chart(List<Double> bars, double high) {
        Line l = wide(CHART).pad(-W).pad(17);
        for (int i = 0; i < BARS; i++) {
            int k = i - (BARS - bars.size());
            if (i > 0) l.pad(1);
            if (k < 0) l.art(NO_BAR, 11);
            else l.art((char) ((k > 0 && bars.get(k) < bars.get(k - 1) * 0.9995 ? BAR_RED : BAR_GREEN) + (int) Math.max(1, Math.min(48, Math.round(bars.get(k) / high * 48)))), 11);
        }
        return l.fill(W);
    }

    // ------------------------------------------------------------ top traders

    void top(Player p) {
        List<Map.Entry<UUID, Store.Account>> all = pl.store.top();
        double price = pl.market.price();
        List<DialogBody> body = new ArrayList<>();
        int own = 0;
        for (int i = 0; i < all.size(); i++) if (all.get(i).getKey().equals(p.getUniqueId())) own = i + 1;
        String rank = "&7Your rank &f" + (own == 0 ? "-" : "#" + own);
        String[] medal = {Text.YELLOW, "&f", "&#F97603"};
        boolean plain = bedrock(p);
        StringBuilder text = new StringBuilder(rank).append("\n");
        List<Line> l = new ArrayList<>(List.of(wide(HEAD).pad(-W).pad(9).art(CROWN, 21).fill(W), row(40, Text.YELLOW + "&lTOP TRADERS", rank), row(40, "&7Who owns the most shares", "&7Price &f$" + Text.money(price)), blank()));
        for (int i = 0; i < Math.min(10, all.size()); i++) {
            Store.Account a = all.get(i).getValue();
            String left = (i < 3 ? medal[i] : "&7") + "#" + (i + 1) + " &f" + a.name, right = "&7" + a.shares + " shares  " + Text.GREEN + "$" + Text.money(a.shares * price);
            text.append("\n").append(left).append(" ").append(right);
            l.add(wide(ROW));
            l.add(row(10, left, right));
        }
        if (all.isEmpty()) {
            text.append("\n&7Nobody owns shares yet.");
            l.add(blank());
            l.add(new Line().cell("&7Nobody owns shares yet.", W, 0, 0));
        }
        body.add(plain ? DialogBody.plainMessage(Text.color(text.toString()), 300) : block(l.toArray(Line[]::new)));
        show(p, Text.YELLOW + "&lTOP TRADERS", body, List.of(), List.of(button("&fRefresh", null, 100, this::top)), button("&fBack", null, 200, q -> main(q, false)), 1);
    }

    // ------------------------------------------------------------ parts

    private static Line wide(char left) { return new Line().art(left, W / 2 + 1).pad(-1).art((char) (left + 1), W / 2 + 1).pad(-1); }

    private static Line boxes(String a, String b, String c) { return new Line().cell(a, BOX, 0, 0).pad(4).cell(b, BOX, 0, 0).pad(4).cell(c, BOX, 0, 0); }

    private static Line blank() { return new Line().pad(W); }

    private static Line row(int left, String a, String b) {
        int right = Line.width(b) + 10;
        return new Line().cell(a, W - right, -1, left).text(b).fill(W);
    }

    private static DialogBody block(Line... lines) {
        Component c = Component.empty().shadowColor(ShadowColor.shadowColor(0, 0, 0, 200));
        for (int i = 0; i < lines.length; i++) c = (i == 0 ? c : c.append(Component.newline())).append(lines[i].build());
        return DialogBody.plainMessage(c, W + 20);
    }

    private ActionButton button(String name, String tip, int width, Consumer<Player> run) {
        ActionButton.Builder b = ActionButton.builder(Text.color(name)).width(width).action(DialogAction.customClick((view, who) -> {
            if (who instanceof Player p) Bukkit.getScheduler().runTask(pl, () -> run.accept(p));
        }, CLICKS));
        return (tip == null ? b : b.tooltip(Text.color(tip))).build();
    }

    private ActionButton slider(String name, String tip, BiConsumer<Player, Integer> run) {
        return ActionButton.builder(Text.color(name)).width(80).tooltip(Text.color(tip)).action(DialogAction.customClick((view, who) -> {
            Float f = view.getFloat("amount");
            int n = f == null || !Float.isFinite(f) ? 0 : Math.round(f);
            if (who instanceof Player p) Bukkit.getScheduler().runTask(pl, () -> run.accept(p, n));
        }, CLICKS)).build();
    }

    private static void show(Player p, String title, List<DialogBody> body, List<DialogInput> inputs, List<ActionButton> buttons, ActionButton exit, int columns) {
        p.showDialog(Dialog.create(r -> r.empty()
            .base(DialogBase.builder(Text.color(title)).canCloseWithEscape(true).pause(false).afterAction(DialogBase.DialogAfterAction.CLOSE).body(body).inputs(inputs).build())
            .type(DialogType.multiAction(buttons).exitAction(exit).columns(columns).build())));
    }

    private static String trim(double d) { return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d); }
}
