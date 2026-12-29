package net.chickensmp.duels;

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
import java.util.UUID;
import java.util.function.BiConsumer;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** The /duel menu. */
final class Screens {
    private static final ClickCallback.Options CLICKS = ClickCallback.Options.builder().uses(-1).lifetime(Duration.ofMinutes(15)).build();
    private final DuelsPlugin pl;

    Screens(DuelsPlugin pl) { this.pl = pl; }

    void main(Player p) {
        UUID u = p.getUniqueId();
        Stats.Row r = pl.stats.of(u);
        int q = pl.teams.queued(u);
        List<UUID> t = pl.teams.of(u);
        List<DialogBody> body = List.of(text("&fFight with &#FCE300your own items&f. The losing side drops everything.\n&fNo way out until one side wins, logging out is a loss."
            + "\n&fWins &#00FC00" + r.wins() + "   &fLosses &#FC0000" + r.losses() + "   &fStreak &#FCE300" + r.streak()
            + "\n&fFFA: everyone against everyone. " + pl.ffa.line()
            + (t.size() == 1 ? "" : "\n&fTeam &#00FC99" + pl.teams.names(t))));
        List<DialogInput> in = List.of(DialogInput.text("player", pl.color("&fPlayer name")).width(200).maxLength(20).initial("").build());
        List<ActionButton> b = new ArrayList<>();
        for (int n = 1; n <= Teams.MAX; n++) {
            int m = n;
            b.add(button((q == n ? "&#FC0000Leave " : "&#00FC00Play ") + n + "v" + n, (x, v) -> pl.teams.queue(x, m)));
        }
        b.add(button(pl.ffa.has(u) ? "&#FC0000Leave FFA" : "&#00FC00Play FFA", (x, v) -> pl.ffa.toggle(x)));
        b.add(button("&#FCE300Challenge", (x, v) -> { if (v == null || v.isBlank()) main(x); else pl.teams.challenge(x, v.trim()); }));
        b.add(button("&#00FC99Your team", (x, v) -> team(x)));
        b.add(button("&#00A4FCTop duelists", (x, v) -> top(x)));
        if (pl.loot.has(u)) b.add(button("&#FCE300Your loot", (x, v) -> pl.loot.open(x)));
        show(p, "&#FC0000&lDUELS", body, in, b, 3, button("&fClose", (x, v) -> { }));
    }

    void team(Player p) {
        UUID u = p.getUniqueId();
        List<UUID> t = pl.teams.of(u);
        boolean leads = pl.teams.leader(u).equals(u);
        StringBuilder s = new StringBuilder("&#00FC99&lYOUR TEAM &7" + t.size() + "/" + Teams.MAX);
        for (UUID m : t) s.append("\n&f").append(pl.name(m)).append(m.equals(t.getFirst()) && t.size() > 1 ? " &#FCE300Leader" : "");
        List<DialogBody> body = List.of(text(s.toString()),
            text("&fThe leader starts the duels for the whole team.\n&fYou can't hurt each other.\n&fIf your team wins, a fallen member gets back\n&fwhat nobody picked up."));
        List<DialogInput> in = leads && t.size() < Teams.MAX ? List.of(DialogInput.text("player", pl.color("&fPlayer name")).width(200).maxLength(20).initial("").build()) : List.of();
        List<ActionButton> b = new ArrayList<>();
        if (!in.isEmpty()) b.add(button("&#00FC00Invite", (x, v) -> { if (v == null || v.isBlank()) team(x); else pl.teams.invite(x, v.trim()); }));
        if (t.size() > 1) b.add(button("&#FC0000Leave team", (x, v) -> pl.teams.leaveTeam(x)));
        b.add(button("&fRefresh", (x, v) -> team(x)));
        show(p, "&#FC0000&lDUEL TEAM", body, in, b, b.size(), button("&fBack", (x, v) -> main(x)));
    }

    void top(Player p) {
        StringBuilder s = new StringBuilder("&#FCE300&lMOST WINS");
        int i = 0;
        for (Stats.Row r : pl.stats.top()) s.append("\n").append(++i == 1 ? "&#FCE300" : i == 2 ? "&f" : i == 3 ? "&#F97603" : "&7").append("#").append(i).append(" &f").append(r.name()).append(" &#00FC00").append(r.wins()).append(" &7/ &#FC0000").append(r.losses());
        if (i == 0) s.append("\n&7Nobody has won a duel yet.");
        show(p, "&#FC0000&lTOP DUELISTS", List.of(text(s.toString())), List.of(), List.of(button("&fRefresh", (x, v) -> top(x))), 1, button("&fBack", (x, v) -> main(x)));
    }

    private DialogBody text(String s) { return DialogBody.plainMessage(pl.color(s), 330); }

    private ActionButton button(String name, BiConsumer<Player, String> run) {
        return ActionButton.builder(pl.color(name)).width(100).action(DialogAction.customClick((view, who) -> {
            String v = view.getText("player");
            if (who instanceof Player p) Bukkit.getScheduler().runTask(pl, () -> { if (!pl.duels.containsKey(p.getUniqueId())) run.accept(p, v); });
        }, CLICKS)).build();
    }

    private void show(Player p, String title, List<DialogBody> body, List<DialogInput> in, List<ActionButton> b, int columns, ActionButton exit) {
        p.showDialog(Dialog.create(r -> r.empty()
            .base(DialogBase.builder(pl.color(title)).canCloseWithEscape(true).pause(false).afterAction(DialogBase.DialogAfterAction.CLOSE).body(new ArrayList<>(body)).inputs(in).build())
            .type(DialogType.multiAction(b).exitAction(exit).columns(columns).build())));
    }
}
