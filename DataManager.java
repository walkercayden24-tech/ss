package eu.codexe.trimssmp;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class DataManager {
    private final TrimsSMP plugin;
    private final File file;
    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();

    public DataManager(TrimsSMP plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        var root = yml.getConfigurationSection("players");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                TrimType trim = TrimType.parse(root.getString(key + ".trim"));
                int kills = root.getInt(key + ".kills", 0);
                if (trim != null) cache.put(uuid, new PlayerData(uuid, trim, kills));
            } catch (IllegalArgumentException ignored) { }
        }
    }

    public synchronized void saveSync() {
        YamlConfiguration yml = new YamlConfiguration();
        for (PlayerData d : cache.values()) {
            yml.set("players." + d.uuid() + ".trim", d.trim().name());
            yml.set("players." + d.uuid() + ".kills", d.kills());
        }
        File tmp = new File(plugin.getDataFolder(), "data.yml.tmp");
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(tmp);
            java.nio.file.Files.move(tmp.toPath(), file.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save data.yml", e);
        }
    }

    public void saveAsync() {
        plugin.getServer().getAsyncScheduler().runNow(plugin, t -> saveSync());
    }

    public PlayerData get(UUID uuid) { return cache.get(uuid); }
    public void put(PlayerData d) { cache.put(d.uuid(), d); }
    public void remove(UUID uuid) { cache.remove(uuid); }
}