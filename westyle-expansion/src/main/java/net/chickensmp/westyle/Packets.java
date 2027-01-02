package net.chickensmp.westyle;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSystemChatMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/** Messages that don't go through WorldEdit's adapter: the deny message and WorldGuard's old plain texts. */
final class Packets extends PacketListenerAbstract {
    private static final Pattern DENY = Pattern.compile("You can't [A-Za-z ]{2,40} here\\.|You can't (enter|leave) this area\\.");
    private final AtomicLong styled;

    Packets(AtomicLong styled) { super(PacketListenerPriority.LOW); this.styled = styled; }

    void register() { PacketEvents.getAPI().getEventManager().registerListener(this); }
    void unregister() { PacketEvents.getAPI().getEventManager().unregisterListener(this); }

    @Override public void onPacketSend(PacketSendEvent e) {
        if (e.getPacketType() != PacketType.Play.Server.SYSTEM_CHAT_MESSAGE) return;
        WrapperPlayServerSystemChatMessage w = new WrapperPlayServerSystemChatMessage(e);
        if (w.isOverlay()) return;
        Component c = w.getMessage();
        // plugin texts with one colour arrive as one text, maybe wrapped in an empty one
        while (c instanceof TextComponent t && t.content().isEmpty() && c.children().size() == 1) c = c.children().get(0);
        if (!(c instanceof TextComponent t) || !c.children().isEmpty()) return;
        if (NamedTextColor.RED.equals(c.color()) && DENY.matcher(t.content()).matches()) w.setOverlay(true);
        else if (NamedTextColor.LIGHT_PURPLE.equals(c.color())) w.setMessage(Style.info(c, true, true));
        else return;
        e.markForReEncode(true);
        styled.incrementAndGet();
    }
}
