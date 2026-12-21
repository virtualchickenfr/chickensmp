package net.chickensmp.extras;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Players muted with ChickenSMPAC (/mute) can't talk in Simple Voice Chat either. */
final class VoiceMute implements VoicechatPlugin {
    private final Extras pl;
    private final Map<UUID, long[]> cache = new ConcurrentHashMap<>(); // [checkedAt, muted 0/1, lastNotice]
    private Object service;
    private Method activeMute, isEffective;

    VoiceMute(Extras pl) { this.pl = pl; }

    static void register(Extras pl) {
        BukkitVoicechatService svc = Bukkit.getServicesManager().load(BukkitVoicechatService.class);
        if (svc == null) { pl.getLogger().info("Simple Voice Chat not found - voice mute off."); return; }
        svc.registerPlugin(new VoiceMute(pl));
        pl.getLogger().info("Voice mute active (ChickenSMPAC mutes also mute voice chat).");
    }

    @Override public String getPluginId() { return "chickensmp_extras"; }

    @Override public void registerEvents(EventRegistration reg) {
        reg.registerEvent(MicrophonePacketEvent.class, this::onMic);
    }

    private void onMic(MicrophonePacketEvent e) {
        if (!pl.getConfig().getBoolean("voice-mute.enabled", true)) return;
        VoicechatConnection c = e.getSenderConnection();
        if (c == null) return;
        UUID id = c.getPlayer().getUuid();
        long now = System.currentTimeMillis();
        long[] st = cache.computeIfAbsent(id, k -> new long[]{0, 0, 0});
        if (now - st[0] > 2000) { st[0] = now; st[1] = muted(id) ? 1 : 0; }
        if (st[1] == 0) return;
        e.cancel();
        if (now - st[2] > 5000) {
            st[2] = now;
            Bukkit.getScheduler().runTask(pl, () -> {
                Player p = Bukkit.getPlayer(id);
                if (p != null) p.sendActionBar(Extras.c(pl.getConfig().getString("voice-mute.message",
                        "&#FC0000You are muted &7- &fvoice chat is disabled.")));
            });
        }
    }

    private boolean muted(UUID id) {
        try {
            if (service == null) {
                Plugin ac = Bukkit.getPluginManager().getPlugin("ChickenSMPAC");
                if (ac == null || !ac.isEnabled()) return false;
                service = ac.getClass().getMethod("service").invoke(ac);
                activeMute = service.getClass().getMethod("activeMute", UUID.class);
            }
            Object pun = activeMute.invoke(service, id);
            if (pun == null) return false;
            if (isEffective == null) isEffective = pun.getClass().getMethod("isEffective");
            return (boolean) isEffective.invoke(pun);
        } catch (Throwable t) {
            service = null;
            return false;
        }
    }
}
