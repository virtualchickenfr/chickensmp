package net.chickensmp.nick;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.Arrays;

/** Client-side only mount: viewers see the tag as the player's passenger, the server never does. */
final class PassengerPackets {
    private final NameTag tag;
    private final PacketListenerCommon listener;

    PassengerPackets(NameTag tag) {
        this.tag = tag;
        this.listener = PacketEvents.getAPI().getEventManager().registerListener(new PacketListener() {
            @Override public void onPacketSend(PacketSendEvent e) {
                Object t = e.getPacketType();
                // the client glues the tag to the head itself; server moves would make it jump behind
                int moved = -1;
                if (t == PacketType.Play.Server.ENTITY_TELEPORT) moved = new WrapperPlayServerEntityTeleport(e).getEntityId();
                else if (t == PacketType.Play.Server.ENTITY_POSITION_SYNC) moved = new WrapperPlayServerEntityPositionSync(e).getId();
                else if (t == PacketType.Play.Server.ENTITY_RELATIVE_MOVE) moved = new WrapperPlayServerEntityRelativeMove(e).getEntityId();
                else if (t == PacketType.Play.Server.ENTITY_RELATIVE_MOVE_AND_ROTATION) moved = new WrapperPlayServerEntityRelativeMoveAndRotation(e).getEntityId();
                else if (t == PacketType.Play.Server.ENTITY_VELOCITY) moved = new WrapperPlayServerEntityVelocity(e).getEntityId();
                if (moved != -1) { if (tag.isTagId(moved)) e.setCancelled(true); return; }
                if (t != PacketType.Play.Server.SET_PASSENGERS) return;
                WrapperPlayServerSetPassengers w = new WrapperPlayServerSetPassengers(e);
                Player p = byId(w.getEntityId());
                if (p == null) return;
                TextDisplay d = tag.tagOf(p.getUniqueId());
                if (d == null) return;
                int id = d.getEntityId();
                int[] ps = w.getPassengers();
                for (int x : ps) if (x == id) return;
                int[] n = Arrays.copyOf(ps, ps.length + 1);
                n[ps.length] = id;
                w.setPassengers(n);
                e.markForReEncode(true);
            }
        }, PacketListenerPriority.NORMAL);
    }

    private static Player byId(int id) {
        for (Player p : Bukkit.getOnlinePlayers()) if (p.getEntityId() == id) return p;
        return null;
    }

    /** Re-sends the mount to everyone who can see the tag (cheap, also fixes freshly shown tags). */
    void send(Player p, TextDisplay d) {
        int[] ps = p.getPassengers().stream().mapToInt(Entity::getEntityId).toArray();
        int[] n = Arrays.copyOf(ps, ps.length + 1);
        n[ps.length] = d.getEntityId();
        for (Player v : p.getWorld().getPlayers()) {
            if (v == p || !v.canSee(d)) continue;
            // not silent: other plugins add their own client-side passengers (relics on the back)
            PacketEvents.getAPI().getPlayerManager().sendPacket(v, new WrapperPlayServerSetPassengers(p.getEntityId(), n));
        }
    }

    void close() { PacketEvents.getAPI().getEventManager().unregisterListener(listener); }
}
