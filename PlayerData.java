package eu.codexe.trimssmp;

import java.util.UUID;

public final class PlayerData {
    private final UUID uuid;
    private TrimType trim;
    private int kills;
    private long lastAbilityMillis;

    public PlayerData(UUID uuid, TrimType trim, int kills) {
        this.uuid = uuid;
        this.trim = trim;
        this.kills = kills;
    }

    public UUID uuid() { return uuid; }
    public TrimType trim() { return trim; }
    public void setTrim(TrimType trim) { this.trim = trim; }
    public int kills() { return kills; }
    public void setKills(int kills) { this.kills = Math.max(0, kills); }
    public void addKill() { kills++; }
    public long lastAbilityMillis() { return lastAbilityMillis; }
    public void setLastAbilityMillis(long v) { lastAbilityMillis = v; }
}