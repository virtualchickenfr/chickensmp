package net.chickensmp.noadv;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateAdvancements;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

import java.util.concurrent.atomic.AtomicLong;

/**
 * No advancement pop-ups (top right) and no advancement messages in chat, in every world.
 * Progress is still saved, so nothing is lost if this is removed. A PlaceholderAPI expansion: loaded with /papi reload.
 */
public final class ChickenNoAdvancements extends PlaceholderExpansion implements Listener, Taskable {
    private final AtomicLong hidden = new AtomicLong();
    private Packets packets;

    @Override public String getIdentifier() { return "chickennoadv"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String getRequiredPlugin() { return "packetevents"; }
    @Override public String onRequest(OfflinePlayer p, String params) { return params.equals("hidden") ? String.valueOf(hidden.get()) : null; }

    @Override public void start() {
        Bukkit.getWorlds().forEach(ChickenNoAdvancements::quiet);
        packets = new Packets();
        PacketEvents.getAPI().getEventManager().registerListener(packets);
    }

    @Override public void stop() {
        if (packets != null) PacketEvents.getAPI().getEventManager().unregisterListener(packets);
        packets = null;
    }

    @EventHandler public void onWorld(WorldLoadEvent e) { quiet(e.getWorld()); }

    @SuppressWarnings("unchecked")
    private static void quiet(World w) {
        GameRule<Boolean> r = (GameRule<Boolean>) Registry.GAME_RULE.get(NamespacedKey.minecraft("show_advancement_messages"));
        if (r != null && !Boolean.FALSE.equals(w.getGameRuleValue(r))) w.setGameRule(r, false);
    }

    /** The packet says itself whether the client may show pop-ups for it. */
    private final class Packets extends PacketListenerAbstract {
        Packets() { super(PacketListenerPriority.HIGH); }

        @Override public void onPacketSend(PacketSendEvent e) {
            if (e.getPacketType() != PacketType.Play.Server.UPDATE_ADVANCEMENTS) return;
            WrapperPlayServerUpdateAdvancements w = new WrapperPlayServerUpdateAdvancements(e);
            if (!w.isShowAdvancements()) return;
            w.setShowAdvancements(false);
            e.markForReEncode(true);
            hidden.incrementAndGet();
        }
    }
}
