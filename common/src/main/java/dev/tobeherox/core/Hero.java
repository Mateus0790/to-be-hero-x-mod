package dev.tobeherox.core;

import java.util.Locale;

/** A hero of the anime the mod lets a player become. Mirrors {@code herox-core}'s {@code Hero}. */
public enum Hero {
    NICE("nice", "Nice", "aqua", 15),
    LUCKY_CYAN("lucky_cyan", "Lucky Cyan", "dark_aqua", 20),
    QUEEN("queen", "Queen", "gold", 25),
    GHOSTBLADE("ghostblade", "Ghostblade", "gray", 20),
    DRAGON_BOY("dragon_boy", "Dragon Boy", "red", 25),
    LOLI("loli", "Loli", "light_purple", 25),
    JOHNNY("johnny", "Johnny", "green", 20),
    AHU("ahu", "Ahu", "yellow", 15),
    X("x", "X", "white", 30);

    private final String id;
    private final String displayName;
    private final String color;
    private final int cooldownSeconds;

    Hero(String id, String displayName, String color, int cooldownSeconds) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.cooldownSeconds = cooldownSeconds;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String color() { return color; }
    public int cooldownSeconds() { return cooldownSeconds; }

    /** The emblem item id, {@code tobeherox:<id>_emblem}. */
    public String emblem() { return Rules.MOD_ID + ":" + id + "_emblem"; }

    /** Loli's suit is technology, not faith: it works without trust. */
    public boolean ignoresTrust() { return this == LOLI; }

    /** The index stored in saved data, 1-based (0 is no hero). */
    public int index() { return ordinal() + 1; }

    public static Hero fromIndex(int index) {
        Hero[] all = values();
        return index >= 1 && index <= all.length ? all[index - 1] : null;
    }

    /** The hero a command word or item id names, or null. */
    public static Hero parse(String word) {
        String w = word.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (w.startsWith("tobeherox:")) w = w.substring("tobeherox:".length());
        if (w.endsWith("_emblem")) w = w.substring(0, w.length() - "_emblem".length());
        switch (w) {
            case "nice": return NICE;
            case "lucky_cyan": case "luckycyan": case "cyan": return LUCKY_CYAN;
            case "queen": return QUEEN;
            case "ghostblade": case "ghost_blade": return GHOSTBLADE;
            case "dragon_boy": case "dragonboy": case "dragon": return DRAGON_BOY;
            case "loli": return LOLI;
            case "johnny": case "johnnys": case "little_johnny": case "big_johnny": return JOHNNY;
            case "ahu": return AHU;
            case "x": case "hero_x": return X;
            default: return null;
        }
    }
}
