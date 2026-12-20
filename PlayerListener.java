package eu.codexe.trimssmp;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.inventory.InventoryType;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerListener implements Listener {
    private final TrimsSMP plugin;
    private final Map<UUID, ItemStack[]> deathArmor = new ConcurrentHashMap<>();

    public PlayerListener(TrimsSMP plugin) { this.plugin = plugin; }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d == null) {
            d = new PlayerData(p.getUniqueId(), plugin.rollTrim(), 0);
            plugin.data().put(d);
            plugin.data().saveAsync();
            plugin.armor().giveStarterSet(p);
            plugin.armor().apply(p, d.kills());
            plugin.msg(p, plugin.msgRaw("assigned")
                    .replace("%trim%", d.trim().display())
                    .replace("%rarity%", plugin.trimRarity(d.trim()).name()));
            plugin.playSound(p, "assign");
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        PlayerData d = plugin.data().get(p.getUniqueId());
        ItemStack[] saved = deathArmor.remove(p.getUniqueId());
        if (saved != null) plugin.getServer().getScheduler().runTask(plugin, () -> {
            plugin.armor().restoreManagedArmor(p, saved);
            if (d != null) plugin.armor().apply(p, d.kills());
        });
    }


    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        ItemStack[] saved = plugin.armor().snapshotManagedArmor(p);
        if (saved == null) return;
        deathArmor.put(p.getUniqueId(), saved);
        // Remove only TrimsSMP-owned armor from death drops; ordinary player gear follows vanilla rules.
        e.getDrops().removeIf(plugin.armor()::isManaged);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.data().saveAsync();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (!e.getPlayer().isSneaking()) return;
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR
                && e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        if (!e.getPlayer().hasPermission("trimssmp.use")) return;
        PlayerData d = plugin.data().get(e.getPlayer().getUniqueId());
        if (d == null) return;
        plugin.ability().activate(e.getPlayer(), d);
    }

    @EventHandler
    public void onGuiClick(InventoryClickEvent e) {
        if (TrimsGui.isOurs(e)) e.setCancelled(true);
    }

    /** Player drops are left untouched; managed armor is protected specifically during death handling. */
    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        // Intentionally allow normal player-controlled drops.
    }
}