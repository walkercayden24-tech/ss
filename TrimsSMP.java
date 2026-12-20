package eu.codexe.trimssmp;

import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class TrimsSMP extends JavaPlugin {
    private DataManager data;
    private ArmorManager armor;
    private AbilityManager ability;
    private final Random random = new Random();
    private final Map<TrimType, Integer> cooldowns = new EnumMap<>(TrimType.class);
    private final Map<TrimType, Rarity> rarities = new EnumMap<>(TrimType.class);
    private final Map<TrimType, String> descriptions = new EnumMap<>(TrimType.class);
    private final Map<TrimType, List<String>> messages = new EnumMap<>(TrimType.class);
    private final List<ArmorManager.Tier> tiers = new ArrayList<>();
    private final Map<String, String> msgs = new java.util.HashMap<>();
    private final Map<String, String> sounds = new java.util.HashMap<>();
    private int killCooldown = 30;
    private boolean ignoreSameIp = false;
    private final List<TrimType> pool = new ArrayList<>();
    private final Map<Rarity, Integer> weights = new EnumMap<>(Rarity.class);

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        data = new DataManager(this);
        data.load();
        armor = new ArmorManager(this);
        ability = new AbilityManager(this);

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new CombatListener(this), this);
        var cmd = getCommand("trims");
        if (cmd != null) {
            TrimsCommand tc = new TrimsCommand(this);
            cmd.setExecutor(tc);
            cmd.setTabCompleter(tc);
        }
        getLogger().info("TrimsSMP enabled with " + TrimType.values().length + " trims.");
    }

    @Override
    public void onDisable() {
        if (data != null) data.saveSync();
    }

    /** Reads config.yml into memory. Safe to call again on /trims reload. */
    public void loadSettings() {
        msgs.clear();
        sounds.clear();
        cooldowns.clear();
        rarities.clear();
        descriptions.clear();
        tiers.clear();
        pool.clear();
        weights.clear();

        ConfigurationSection m = getConfig().getConfigurationSection("messages");
        if (m != null) for (String k : m.getKeys(false)) msgs.put(k, color(m.getString(k, "")));

        ConfigurationSection s = getConfig().getConfigurationSection("sounds");
        if (s != null) for (String k : s.getKeys(false)) sounds.put(k, s.getString(k, ""));

        killCooldown = getConfig().getInt("progression.kill-cooldown-seconds", 30);
        ignoreSameIp = getConfig().getBoolean("progression.ignore-same-ip", false);

        ConfigurationSection tierSec = getConfig().getConfigurationSection("progression.tiers");
        if (tierSec != null) {
            for (String idx : tierSec.getKeys(false)) {
                ConfigurationSection t = tierSec.getConfigurationSection(idx);
                if (t == null) continue;
                tiers.add(new ArmorManager.Tier(t.getInt("kills"), t.getString("material", "LEATHER"),
                        t.getInt("protection", 1), t.getInt("unbreaking", 1)));
            }
        }
        if (tiers.isEmpty()) tiers.add(new ArmorManager.Tier(0, "LEATHER", 1, 1));
        tiers.sort((a, b) -> Integer.compare(a.kills(), b.kills()));

        ConfigurationSection r = getConfig().getConfigurationSection("rarities");
        if (r != null) for (String k : r.getKeys(false)) {
            Rarity rar = Rarity.parse(k);
            if (rar != null) weights.put(rar, r.getInt(k + ".weight", 1));
        }

        ConfigurationSection tr = getConfig().getConfigurationSection("trims");
        if (tr != null) for (String k : tr.getKeys(false)) {
            TrimType t = TrimType.parse(k);
            if (t == null) continue;
            cooldowns.put(t, tr.getInt(k + ".cooldown", 30));
            Rarity rar = Rarity.parse(tr.getString(k + ".rarity", "COMMON"));
            rarities.put(t, rar == null ? Rarity.COMMON : rar);
            descriptions.put(t, describe(t));
            pool.add(t);
        }
        for (TrimType t : TrimType.values()) {
            if (!cooldowns.containsKey(t)) {
                cooldowns.put(t, 30);
                rarities.put(t, Rarity.COMMON);
                descriptions.put(t, describe(t));
                pool.add(t);
            }
        }
    }

    private String describe(TrimType t) {
        return switch (t) {
            case SENTRY -> "Brief resistance to incoming damage.";
            case DUNE -> "Slows nearby force by stunning yourself briefly.";
            case COAST -> "Dolphin's grace for a short swim.";
            case WILD -> "A burst of speed.";
            case WARD -> "Golden absorption shield.";
            case EYE -> "See clearly in the dark.";
            case VEX -> "Short surge of strength.";
            case TIDE -> "Breathe underwater.";
            case SNOUT -> "Sense nearby danger, costs some stability.";
            case RIB -> "Quick regeneration.";
            case SPIRE -> "Leap higher.";
            case WAYFINDER -> "Glow so allies can track you.";
            case SHAPER -> "Mine and work faster.";
            case SILENCE -> "Vanish briefly.";
            case RAISER -> "Strength and resistance together.";
            case HOST -> "Regeneration and absorption, the stronghold trim.";
            case FLOW -> "Fast movement and calm drips.";
            case BOLT -> "Lightning speed and a big jump.";
        };
    }

    /** Picks a random trim weighted by rarity. */
    public TrimType rollTrim() {
        int total = 0;
        for (TrimType t : pool) total += weights.getOrDefault(rarities.get(t), 1);
        int roll = random.nextInt(Math.max(1, total));
        for (TrimType t : pool) {
            roll -= weights.getOrDefault(rarities.get(t), 1);
            if (roll < 0) return t;
        }
        return pool.get(0);
    }

    public DataManager data() { return data; }
    public ArmorManager armor() { return armor; }
    public AbilityManager ability() { return ability; }
    public int trimCooldown(TrimType t) { return cooldowns.getOrDefault(t, 30); }
    public Rarity trimRarity(TrimType t) { return rarities.getOrDefault(t, Rarity.COMMON); }
    public String trimDescription(TrimType t) { return descriptions.getOrDefault(t, ""); }
    public int killCooldownSeconds() { return killCooldown; }
    public boolean ignoreSameIp() { return ignoreSameIp; }
    public List<ArmorManager.Tier> tiers() { return tiers; }

    public String rarityColor(TrimType t) {
        return switch (trimRarity(t)) {
            case COMMON -> "§f";
            case UNCOMMON -> "§a";
            case RARE -> "§9";
            case LEGENDARY -> "§6";
        };
    }

    /** Next armor tier above the given kill count, or null at max. */
    public ArmorManager.Tier nextTier(int kills) {
        for (ArmorManager.Tier t : tiers) if (t.kills() > kills) return t;
        return null;
    }

    public String msgRaw(String key) {
        return msgs.getOrDefault(key, "");
    }

    public void msg(Player p, String text) {
        p.sendMessage(msgs.getOrDefault("prefix", "") + text);
    }

    public void playSound(Player p, String key) {
        String name = sounds.get(key);
        if (name == null || name.isEmpty()) return;
        try {
            p.playSound(p.getLocation(), Sound.valueOf(name), 1f, 1f);
        } catch (IllegalArgumentException ignored) { }
    }

    private static String color(String s) {
        return s.replace('&', '§');
    }
}