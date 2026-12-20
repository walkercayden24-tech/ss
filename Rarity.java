package eu.codexe.trimssmp;

public enum Rarity {
    COMMON, UNCOMMON, RARE, LEGENDARY;

    public static Rarity parse(String s) {
        if (s == null) return null;
        for (Rarity r : values()) {
            if (r.name().equalsIgnoreCase(s)) return r;
        }
        return null;
    }
}