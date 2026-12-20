package eu.codexe.trimssmp;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.persistence.PersistentDataType;

public final class ArmorManager {
    private final TrimsSMP plugin;
    private final NamespacedKey managedKey;

    public ArmorManager(TrimsSMP plugin) {
        this.plugin = plugin;
        this.managedKey = new NamespacedKey(plugin, "managed_progression_armor");
    }

    public record Tier(int kills, String material, int protection, int unbreaking) {}

    public Tier tierFor(int kills) {
        Tier best = null;
        for (Tier t : plugin.tiers()) {
            if (kills >= t.kills()) best = t;
        }
        return best != null ? best : plugin.tiers().get(0);
    }

    public boolean isManaged(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        Byte marker = item.getItemMeta().getPersistentDataContainer()
                .get(managedKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    public boolean hasManagedArmor(Player p) {
        EntityEquipment eq = p.getEquipment();
        if (eq == null) return false;
        return isManaged(eq.getHelmet()) || isManaged(eq.getChestplate())
                || isManaged(eq.getLeggings()) || isManaged(eq.getBoots());
    }

    /** Upgrades only armor created and tracked by this plugin; never overwrites player-owned gear. */
    public void apply(Player p, int kills) {
        EntityEquipment eq = p.getEquipment();
        if (eq == null) return;

        ItemStack[] pieces = {eq.getHelmet(), eq.getChestplate(), eq.getLeggings(), eq.getBoots()};
        boolean found = false;
        for (ItemStack piece : pieces) if (isManaged(piece)) found = true;
        if (!found) return;

        PlayerData playerData = plugin.data().get(p.getUniqueId());
        TrimType trimType = playerData == null ? TrimType.SENTRY : playerData.trim();
        Tier tier = tierFor(kills);
        Material[] mats = armorMaterials(tier.material());
        ArmorTrim visualTrim = new ArmorTrim(trimMaterial(trimType), trimPattern(trimType));

        for (int i = 0; i < pieces.length; i++) {
            ItemStack old = pieces[i];
            if (!isManaged(old)) continue; // preserve any non-plugin armor slot exactly
            ItemStack upgraded = old.clone();
            if (upgraded.getType() != mats[i]) upgraded.setType(mats[i]);

            upgraded.removeEnchantment(Enchantment.PROTECTION);
            upgraded.removeEnchantment(Enchantment.UNBREAKING);
            if (tier.protection() > 0) upgraded.addUnsafeEnchantment(Enchantment.PROTECTION, tier.protection());
            if (tier.unbreaking() > 0) upgraded.addUnsafeEnchantment(Enchantment.UNBREAKING, tier.unbreaking());

            ItemMeta rawMeta = upgraded.getItemMeta();
            rawMeta.setUnbreakable(true);
            rawMeta.getPersistentDataContainer().set(managedKey, PersistentDataType.BYTE, (byte) 1);
            upgraded.setItemMeta(rawMeta);
            if (upgraded.getItemMeta() instanceof ArmorMeta meta) {
                meta.setTrim(visualTrim);
                meta.getPersistentDataContainer().set(managedKey, PersistentDataType.BYTE, (byte) 1);
                meta.setUnbreakable(true);
                upgraded.setItemMeta(meta);
            }
            pieces[i] = upgraded;
        }

        eq.setHelmet(pieces[0]);
        eq.setChestplate(pieces[1]);
        eq.setLeggings(pieces[2]);
        eq.setBoots(pieces[3]);
    }

    private TrimPattern trimPattern(TrimType trim) {
        return switch (trim) {
            case SENTRY -> TrimPattern.SENTRY;
            case DUNE -> TrimPattern.DUNE;
            case COAST -> TrimPattern.COAST;
            case WILD -> TrimPattern.WILD;
            case WARD -> TrimPattern.WARD;
            case EYE -> TrimPattern.EYE;
            case VEX -> TrimPattern.VEX;
            case TIDE -> TrimPattern.TIDE;
            case SNOUT -> TrimPattern.SNOUT;
            case RIB -> TrimPattern.RIB;
            case SPIRE -> TrimPattern.SPIRE;
            case WAYFINDER -> TrimPattern.WAYFINDER;
            case SHAPER -> TrimPattern.SHAPER;
            case SILENCE -> TrimPattern.SILENCE;
            case RAISER -> TrimPattern.RAISER;
            case HOST -> TrimPattern.HOST;
            case FLOW -> TrimPattern.FLOW;
            case BOLT -> TrimPattern.BOLT;
        };
    }

    private TrimMaterial trimMaterial(TrimType trim) {
        return switch (plugin.trimRarity(trim)) {
            case COMMON -> TrimMaterial.IRON;
            case UNCOMMON -> TrimMaterial.GOLD;
            case RARE -> TrimMaterial.DIAMOND;
            case LEGENDARY -> TrimMaterial.NETHERITE;
        };
    }

    private Material[] armorMaterials(String tier) {
        return switch (tier) {
            case "CHAINMAIL" -> new Material[]{Material.CHAINMAIL_HELMET, Material.CHAINMAIL_CHESTPLATE, Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS};
            case "IRON" -> new Material[]{Material.IRON_HELMET, Material.IRON_CHESTPLATE, Material.IRON_LEGGINGS, Material.IRON_BOOTS};
            case "DIAMOND" -> new Material[]{Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS};
            case "NETHERITE" -> new Material[]{Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE, Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS};
            default -> new Material[]{Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS};
        };
    }

    public ItemStack[] snapshotManagedArmor(Player p) {
        EntityEquipment eq = p.getEquipment();
        if (eq == null) return null;
        ItemStack[] current = {eq.getHelmet(), eq.getChestplate(), eq.getLeggings(), eq.getBoots()};
        boolean any = false;
        ItemStack[] saved = new ItemStack[4];
        for (int i = 0; i < current.length; i++) {
            if (isManaged(current[i])) {
                saved[i] = current[i].clone();
                any = true;
            }
        }
        return any ? saved : null;
    }

    public void restoreManagedArmor(Player p, ItemStack[] saved) {
        if (saved == null) return;
        EntityEquipment eq = p.getEquipment();
        if (eq == null) return;
        ItemStack[] current = {eq.getHelmet(), eq.getChestplate(), eq.getLeggings(), eq.getBoots()};
        for (int i = 0; i < saved.length; i++) {
            if (saved[i] == null) continue;
            // Restore only the plugin-owned piece; do not replace a player's own armor.
            if (current[i] == null || current[i].getType().isAir() || isManaged(current[i])) current[i] = saved[i].clone();
        }
        eq.setHelmet(current[0]);
        eq.setChestplate(current[1]);
        eq.setLeggings(current[2]);
        eq.setBoots(current[3]);
    }

    public void giveStarterSet(Player p) {
        EntityEquipment eq = p.getEquipment();
        if (eq == null) return;
        eq.setHelmet(managed(new ItemStack(Material.LEATHER_HELMET)));
        eq.setChestplate(managed(new ItemStack(Material.LEATHER_CHESTPLATE)));
        eq.setLeggings(managed(new ItemStack(Material.LEATHER_LEGGINGS)));
        eq.setBoots(managed(new ItemStack(Material.LEATHER_BOOTS)));
    }

    private ItemStack managed(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        meta.setUnbreakable(true);
        meta.getPersistentDataContainer().set(managedKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }
}
