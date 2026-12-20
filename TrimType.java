package eu.codexe.trimssmp;

import java.util.Locale;

public enum TrimType {
    SENTRY, DUNE, COAST, WILD, WARD, EYE, VEX, TIDE, SNOUT, RIB,
    SPIRE, WAYFINDER, SHAPER, SILENCE, RAISER, HOST, FLOW, BOLT;

    public String display() {
        String s = name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static TrimType parse(String s) {
        if (s == null) return null;
        for (TrimType t : values()) {
            if (t.name().equalsIgnoreCase(s)) return t;
        }
        return null;
    }
}