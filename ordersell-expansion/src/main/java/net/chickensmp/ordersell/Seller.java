package net.chickensmp.ordersell;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.ClickType;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Uses the menus of the Order plugin for a player, like his client would, but without showing them: a handler right in front
 * of the plugin's own one keeps the window packets away from the client and sends the clicks. The Order plugin does the whole
 * delivery itself (checks, payment, message to the buyer). Clicks of the player are ignored while this runs (a few ticks).
 */
final class Seller extends ChannelDuplexHandler {
    private static final String NAME = "chicken_ordersell", BEFORE = "order_gui";
    private static final Set<String> MUTE = Set.of("minecraft:ui.button.click", "minecraft:block.chest.open");

    private final Player player;
    private final Channel channel;
    private ChannelHandlerContext ctx;
    private int id = -1, state, rev;
    private List<net.minecraft.world.item.ItemStack> items = List.of();

    /** What is on the screen: rev counts up with every change. */
    record Screen(int id, int rev, List<ItemStack> items) {
        /** Slots of the menu itself, without the 36 of the player. */
        int size() { return id < 0 ? 0 : items.size() - 36; }
        ItemStack at(int slot) { return slot < size() ? items.get(slot) : null; }
        boolean empty() { for (int i = 0; i < size(); i++) if (!items.get(i).isEmpty()) return false; return size() > 0; }
    }

    Seller(Player player) {
        this.player = player;
        this.channel = ((CraftPlayer) player).getHandle().connection.connection.channel;
    }

    boolean start() {
        if (channel.pipeline().get(BEFORE) == null) return false;
        if (channel.pipeline().get(NAME) != null) channel.pipeline().remove(NAME);
        channel.pipeline().addBefore(BEFORE, NAME, this);
        return true;
    }

    void stop() {
        if (channel.pipeline().get(NAME) == this) channel.pipeline().remove(this);
        if (player.isOnline()) player.updateInventory();
    }

    synchronized Screen screen() {
        List<ItemStack> out = new ArrayList<>(items.size());
        for (net.minecraft.world.item.ItemStack it : items) out.add(CraftItemStack.asBukkitCopy(it));
        return new Screen(items.size() < 36 ? -1 : id, rev, out);
    }

    synchronized int rev() { return rev; }

    void click(int slot) {
        ServerboundContainerClickPacket p;
        synchronized (this) {
            p = new ServerboundContainerClickPacket(id, state, (short) slot, (byte) 0, ClickType.PICKUP, Int2ObjectMaps.emptyMap(), HashedStack.EMPTY);
        }
        ChannelHandlerContext c = ctx;
        if (c != null) channel.eventLoop().execute(() -> c.fireChannelRead(p));
    }

    @Override public void handlerAdded(ChannelHandlerContext c) { ctx = c; }

    @Override public void channelRead(ChannelHandlerContext c, Object msg) throws Exception {
        if (msg instanceof ServerboundContainerClickPacket || msg instanceof ServerboundContainerClosePacket || msg instanceof ServerboundContainerButtonClickPacket) return;
        super.channelRead(c, msg);
    }

    @Override public void write(ChannelHandlerContext c, Object msg, ChannelPromise done) throws Exception {
        if (hide(msg)) done.setSuccess(); else super.write(c, msg, done);
    }

    private synchronized boolean hide(Object msg) {
        switch (msg) {
            case ClientboundOpenScreenPacket p -> { id = p.getContainerId(); items = List.of(); rev++; }
            case ClientboundContainerSetContentPacket p -> {
                if (p.containerId() == 0) return false;
                if (p.containerId() == id) { items = new ArrayList<>(p.items()); state = p.stateId(); rev++; }
            }
            case ClientboundContainerSetSlotPacket p -> {
                if (p.getContainerId() == 0) return false;
                if (p.getContainerId() == id && p.getSlot() >= 0 && p.getSlot() < items.size()) { items.set(p.getSlot(), p.getItem()); state = p.getStateId(); rev++; }
            }
            case ClientboundContainerSetDataPacket p -> { return p.getContainerId() != 0; }
            case ClientboundContainerClosePacket p -> { id = -1; items = List.of(); rev++; }
            case ClientboundSoundPacket p -> { return MUTE.contains(p.getSound().value().location().toString()); }
            default -> { return false; }
        }
        return true;
    }
}
