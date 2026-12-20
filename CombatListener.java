package eu.codexe.trimssmp;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CombatListener implements Listener {
    private final TrimsSMP plugin;
    // victim -> (killer -> last counted millis), prevents repeated farming of the same victim
    private final Map<UUID, Map<UUID, Long>> lastKill = new ConcurrentHashMap<>();

    public CombatListener(TrimsSMP plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return; // environmental / self deaths ignored
        if (victim.getLastDamageCause() == null) return;

        long now = System.currentTimeMillis();
        long window = plugin.killCooldownSeconds() * 1000L;
        Map<UUID, Long> byKiller = lastKill.computeIfAbsent(victim.getUniqueId(), k -> new ConcurrentHashMap<>());
        Long last = byKiller.get(killer.getUniqueId());
        if (last != null && now - last < window) return; // farming guard
        byKiller.put(killer.getUniqueId(), now);

        if (plugin.ignoreSameIp() && sameIp(victim, killer)) return;

        PlayerData d = plugin.data().get(killer.getUniqueId());
        if (d == null) return;
        int before = d.kills();
        d.addKill();
        int after = d.kills();
        plugin.data().saveAsync();

        ArmorManager.Tier oldTier = plugin.armor().tierFor(before);
        ArmorManager.Tier newTier = plugin.armor().tierFor(after);
        plugin.armor().apply(killer, after);
        if (oldTier != newTier) {
            plugin.msg(killer, plugin.msgRaw("upgraded").replace("%tier%", newTier.material()));
            plugin.playSound(killer, "upgrade");
        }
        plugin.msg(killer, plugin.msgRaw("kill-progress")
                .replace("%kills%", String.valueOf(after))
                .replace("%next%", plugin.nextTier(after) == null ? "MAX" : String.valueOf(plugin.nextTier(after).kills())));
    }

    private boolean sameIp(Player a, Player b) {
        var x = a.getAddress();
        var y = b.getAddress();
        return x != null && y != null && x.getAddress().equals(y.getAddress());
    }
}