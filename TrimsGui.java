package eu.codexe.trimssmp;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Bukkit;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;

public final class TrimsGui {
    public static final String TITLE = "§6TrimsSMP";
    private final TrimsSMP plugin;

    public TrimsGui(TrimsSMP plugin) { this.plugin = plugin; }

    public void open(Player p) {
        PlayerData d = plugin.data().get(p.getUniqueId());
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        if (d == null) {
            inv.setItem(13, item(Material.BARRIER, "§cNo trim data", List.of("§7Join again or ask an admin.")));
            p.openInventory(inv);
            return;
        }
        TrimType t = d.trim();
        ArmorManager.Tier tier = plugin.armor().tierFor(d.kills());
        ArmorManager.Tier next = plugin.nextTier(d.kills());

        int cd = plugin.trimCooldown(t);
        long left = plugin.ability().remaining(d, cd);

        inv.setItem(4, item(Material.NETHER_STAR, "§e" + t.display(), List.of(
                "§7Rarity: " + plugin.rarityColor(t) + plugin.trimRarity(t).name(),
                "§7Cooldown: §f" + cd + "s §8(now: " + (left == 0 ? "§aready" : "§c" + left + "s") + "§8)",
                "§7" + plugin.trimDescription(t))));

        inv.setItem(11, item(Material.BLAZE_POWDER, "§bAbility", List.of(
                "§7Shift + Right-click to use.",
                "§f" + plugin.trimDescription(t))));

        inv.setItem(13, item(Material.IRON_SWORD, "§cKills: §f" + d.kills(), List.of(
                "§7Next milestone: §f" + (next == null ? "MAX" : next.kills() + " kills"),
                next == null ? "§6You reached netherite!" : "§7Need §f" + (next.kills() - d.kills()) + "§7 more kills.")));

        inv.setItem(15, item(Material.DIAMOND_CHESTPLATE, "§6Armor upgrade", List.of(
                "§7Material: §f" + tier.material(),
                "§7Protection: §f" + tier.protection() + " §8| §7Unbreaking: §f" + tier.unbreaking())));

        p.openInventory(inv);
    }

    public static boolean isOurs(InventoryClickEvent e) {
        return e.getView().getTitle().equals(TITLE);
    }

    private ItemStack item(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(name);
        List<String> l = new ArrayList<>(lore);
        meta.setLore(l);
        it.setItemMeta(meta);
        return it;
    }
}