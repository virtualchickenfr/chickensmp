package net.chickensmp.dungeons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Small in-memory parties (leader + up to max-1 members) and invites. */
final class Party {
    final UUID leader;
    final Set<UUID> members = new LinkedHashSet<>();

    Party(UUID leader) {
        this.leader = leader;
        members.add(leader);
    }

    List<Player> online() {
        List<Player> r = new ArrayList<>();
        for (UUID u : members) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) r.add(p);
        }
        return r;
    }

    static final class Manager {
        private final Map<UUID, Party> byPlayer = new HashMap<>();
        /** invited player -> (leader -> expiry millis) */
        private final Map<UUID, Map<UUID, Long>> invites = new HashMap<>();

        Party of(UUID u) {
            return byPlayer.get(u);
        }

        /** The player's party, or a new solo party. */
        Party ensure(UUID u) {
            return byPlayer.computeIfAbsent(u, Party::new);
        }

        void invite(UUID leader, UUID target) {
            invites.computeIfAbsent(target, k -> new HashMap<>()).put(leader, System.currentTimeMillis() + 60_000);
        }

        /** Returns the leader whose invite was accepted, or null. */
        UUID accept(UUID target, UUID leader) {
            Map<UUID, Long> m = invites.get(target);
            if (m == null) return null;
            m.values().removeIf(t -> t < System.currentTimeMillis());
            if (leader == null && m.size() == 1) leader = m.keySet().iterator().next();
            if (leader == null || !m.containsKey(leader)) return null;
            m.remove(leader);
            return leader;
        }

        Set<UUID> pendingFor(UUID target) {
            Map<UUID, Long> m = invites.get(target);
            if (m == null) return Set.of();
            m.values().removeIf(t -> t < System.currentTimeMillis());
            return m.keySet();
        }

        void join(Party p, UUID u) {
            leave(u);
            p.members.add(u);
            byPlayer.put(u, p);
        }

        /** Removes the player from his party; a leaving leader disbands it. Returns the old party. */
        Party leave(UUID u) {
            Party p = byPlayer.remove(u);
            if (p == null) return null;
            p.members.remove(u);
            if (p.leader.equals(u)) {
                for (UUID m : p.members) byPlayer.remove(m);
                p.members.clear();
            } else if (p.members.size() <= 1 && !p.members.isEmpty()) {
                // leader alone again: keep the party object so he can keep inviting
            }
            return p;
        }

        void clearInvites(UUID u) {
            invites.remove(u);
            for (Map<UUID, Long> m : invites.values()) m.remove(u);
        }
    }
}
