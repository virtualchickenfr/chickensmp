package net.chickensmp.dungeons;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityPositionSync;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityRelativeMove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityRelativeMoveAndRotation;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityVelocity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetPassengers;
import java.util.Arrays;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

/** Client-side mount of the weapons on the back; works together with the name tags of ChickenSMPNick. */
final class BackPackets {
    private final PacketListenerCommon listener;

    BackPackets(BackWeapons bw) {
        listener = PacketEvents.getAPI().getEventManager().registerListener(new PacketListener() {
            @Override
            public void onPacketSend(PacketSendEvent e) {
                Object t = e.getPacketType();
                int moved = -1;
                if (t == PacketType.Play.Server.ENTITY_TELEPORT) moved = new WrapperPlayServerEntityTeleport(e).getEntityId();
                else if (t == PacketType.Play.Server.ENTITY_POSITION_SYNC) moved = new WrapperPlayServerEntityPositionSync(e).getId();
                else if (t == PacketType.Play.Server.ENTITY_RELATIVE_MOVE) moved = new WrapperPlayServerEntityRelativeMove(e).getEntityId();
                else if (t == PacketType.Play.Server.ENTITY_RELATIVE_MOVE_AND_ROTATION) moved = new WrapperPlayServerEntityRelativeMoveAndRotation(e).getEntityId();
                else if (t == PacketType.Play.Server.ENTITY_VELOCITY) moved = new WrapperPlayServerEntityVelocity(e).getEntityId();
                if (moved != -1) {
                    if (bw.isDisplay(moved)) e.setCancelled(true); // the client moves it with the player
                    return;
                }
                if (t != PacketType.Play.Server.SET_PASSENGERS) return;
                WrapperPlayServerSetPassengers w = new WrapperPlayServerSetPassengers(e);
                Integer id = bw.displayOf(w.getEntityId());
                if (id == null) return;
                int[] ps = w.getPassengers();
                for (int x : ps) if (x == id) return;
                w.setPassengers(with(ps, id));
                e.markForReEncode(true);
            }
        }, PacketListenerPriority.NORMAL);
    }

    private static int[] with(int[] a, int id) {
        int[] n = Arrays.copyOf(a, a.length + 1);
        n[a.length] = id;
        return n;
    }

    /** Not silent on purpose: other plugins add their own client-side passengers (name tags) to this packet. */
    void send(Player p, ItemDisplay d) {
        int[] n = with(p.getPassengers().stream().mapToInt(Entity::getEntityId).toArray(), d.getEntityId());
        for (Player v : p.getWorld().getPlayers()) {
            if (!v.canSee(d)) continue;
            PacketEvents.getAPI().getPlayerManager().sendPacket(v, new WrapperPlayServerSetPassengers(p.getEntityId(), n));
        }
    }

    /** Mounts entities on another one for a single viewer only. */
    static void mount(Player v, int vehicle, int[] passengers) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(v, new WrapperPlayServerSetPassengers(vehicle, passengers));
    }

    void close() {
        PacketEvents.getAPI().getEventManager().unregisterListener(listener);
    }
}
