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
        Stats.Row r = pl.stats.of(p.getUniqueId());
        boolean q = pl.queued(p.getUniqueId());
        List<DialogBody> body = List.of(
            text("&#FCE300&lHOW IT WORKS\n&fYou fight with &#FCE300your own items&f.\n&fThe loser drops everything, the winner takes it.\n&fThere is no way out until one of you wins.\n&fLogging out counts as a loss."),
            text("&#00A4FC&lYOUR DUELS\n&fWins &#00FC00" + r.wins() + "   &fLosses &#FC0000" + r.losses() + "   &fStreak &#FCE300" + r.streak()));
        List<DialogInput> in = List.of(DialogInput.text("player", pl.color("&fPlayer name")).width(200).maxLength(20).initial("").build());
        List<ActionButton> b = List.of(
            button(q ? "&#FC0000Leave the queue" : "&#00FC00Find an opponent", (x, v) -> pl.join(x)),
            button("&#FCE300Challenge player", (x, v) -> { if (v == null || v.isBlank()) main(x); else pl.challenge(x, v.trim()); }),
            button("&#00A4FCTop duelists", (x, v) -> top(x)));
        show(p, "&#FC0000&lDUELS", body, in, b, button("&fClose", (x, v) -> { }));
    }

    void top(Player p) {
        StringBuilder s = new StringBuilder("&#FCE300&lMOST WINS");
        int i = 0;
        for (Stats.Row r : pl.stats.top()) s.append("\n").append(++i == 1 ? "&#FCE300" : i == 2 ? "&f" : i == 3 ? "&#F97603" : "&7").append("#").append(i).append(" &f").append(r.name()).append(" &#00FC00").append(r.wins()).append(" &7/ &#FC0000").append(r.losses());
        if (i == 0) s.append("\n&7Nobody has won a duel yet.");
        show(p, "&#FC0000&lTOP DUELISTS", List.of(text(s.toString())), List.of(), List.of(button("&fRefresh", (x, v) -> top(x))), button("&fBack", (x, v) -> main(x)));
    }

    private DialogBody text(String s) { return DialogBody.plainMessage(pl.color(s), 300); }

    private ActionButton button(String name, BiConsumer<Player, String> run) {
        return ActionButton.builder(pl.color(name)).width(130).action(DialogAction.customClick((view, who) -> {
            String v = view.getText("player");
            if (who instanceof Player p) Bukkit.getScheduler().runTask(pl, () -> { if (!pl.duels.containsKey(p.getUniqueId())) run.accept(p, v); });
        }, CLICKS)).build();
    }

    private void show(Player p, String title, List<DialogBody> body, List<DialogInput> in, List<ActionButton> b, ActionButton exit) {
        p.showDialog(Dialog.create(r -> r.empty()
            .base(DialogBase.builder(pl.color(title)).canCloseWithEscape(true).pause(false).afterAction(DialogBase.DialogAfterAction.CLOSE).body(new ArrayList<>(body)).inputs(in).build())
            .type(DialogType.multiAction(b).exitAction(exit).columns(1).build())));
    }
}
