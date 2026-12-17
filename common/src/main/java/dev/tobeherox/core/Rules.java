package dev.tobeherox.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The game rules, a line-by-line mirror of {@code herox-core/src/lib.rs}. The golden test
 * ({@code tools/check_parity.sh}) checks both produce the same commands.
 */
public final class Rules {
    private Rules() {}

    public static final String MOD_ID = "tobeherox";
    public static final int STARTING_TRUST = 100;
    public static final int MAX_VALUE = 999_999;
    public static final int VILLAIN_FEAR = 50;
    public static final int X_TRUST = 1_000;
    public static final int PUBLIC_WATCH_SECONDS = 30;
    public static final int PUBLIC_WATCH_TRUST = 2;
    public static final int FEAR_DECAY_SECONDS = 60;
    public static final String OBJ_TRUST = "herox_trust";
    public static final String OBJ_DAMAGE = "herox_dmg";
    public static final String OBJ_TMP = "herox_tmp";
    public static final String HOSTILE_TAG = "#tobeherox:hostile";

    public static int tierOf(int value) {
        if (value <= 99) return 0;
        if (value <= 999) return 1;
        if (value <= 9_999) return 2;
        return 3;
    }

    public static Msg tierName(int tier) {
        switch (tier) {
            case 0: return new Msg("tier.tobeherox.0", "Rookie");
            case 1: return new Msg("tier.tobeherox.1", "Rising Hero");
            case 2: return new Msg("tier.tobeherox.2", "Top Hero");
            default: return new Msg("tier.tobeherox.3", "Legend");
        }
    }

    /** {trust, fear} for killing an entity of {@code kind}. */
    public static int[] killOutcome(String kind) {
        String k = kind.startsWith("minecraft:") ? kind.substring("minecraft:".length()) : kind;
        switch (k) {
            case "ender_dragon": case "wither": return new int[] {500, 0};
            case "warden": return new int[] {200, 0};
            case "elder_guardian": return new int[] {100, 0};
            case "ravager": case "evoker": return new int[] {25, 0};
            case "pillager": case "vindicator": case "illusioner": case "witch": case "vex":
                return new int[] {15, 0};
            case "piglin_brute": case "breeze": case "creaking": return new int[] {12, 0};
            case "zombie": case "husk": case "drowned": case "skeleton": case "stray": case "bogged":
            case "creeper": case "spider": case "cave_spider": case "enderman": case "slime":
            case "magma_cube": case "phantom": case "blaze": case "ghast": case "wither_skeleton":
            case "zombie_villager": case "zoglin": case "hoglin": case "silverfish": case "endermite":
            case "shulker": case "guardian": case "zombified_piglin": case "piglin": case "parched":
            case "camel_husk":
                return new int[] {5, 0};
            case "villager": case "wandering_trader": return new int[] {-50, 25};
            case "iron_golem": case "snow_golem": case "copper_golem": return new int[] {-30, 15};
            case "player": return new int[] {-30, 20};
            case "cat": case "wolf": case "parrot": case "horse": case "donkey": case "mule":
            case "llama": case "fox": case "allay": case "axolotl": case "sniffer": case "happy_ghast":
                return new int[] {-10, 5};
            default: return new int[] {0, 0};
        }
    }

    /** One entry of the ranking. */
    public static final class Entry<T> {
        public final String name;
        public final int trust;
        public final T value;

        public Entry(String name, int trust, T value) {
            this.name = name;
            this.trust = trust;
            this.value = value;
        }
    }

    /** Highest trust first, then by name. */
    public static <T> List<Entry<T>> ranking(List<Entry<T>> entries) {
        List<Entry<T>> v = new ArrayList<>(entries);
        v.sort(Comparator.<Entry<T>>comparingInt(e -> -e.trust).thenComparing(e -> e.name));
        return v;
    }

    /** The leader, if crowned X. */
    public static <T> Entry<T> crowned(List<Entry<T>> ranked) {
        return !ranked.isEmpty() && ranked.get(0).trust >= X_TRUST ? ranked.get(0) : null;
    }

    public static String uuidString(UUID uuid) {
        return uuid.toString();
    }

    public static String uuidIntArray(UUID uuid) {
        long hi = uuid.getMostSignificantBits();
        long lo = uuid.getLeastSignificantBits();
        return "[I;" + (int) (hi >> 32) + "," + (int) hi + "," + (int) (lo >> 32) + "," + (int) lo + "]";
    }

    public static List<String> setupCommands() {
        List<String> c = new ArrayList<>();
        c.add("scoreboard objectives add " + OBJ_TRUST + " dummy {\"text\":\"Trust\",\"color\":\"aqua\"}");
        c.add("scoreboard objectives setdisplay list " + OBJ_TRUST);
        c.add("scoreboard objectives add " + OBJ_DAMAGE + " minecraft.custom:minecraft.damage_taken");
        c.add("scoreboard objectives add " + OBJ_TMP + " dummy");
        return c;
    }

    /** What a power does: commands run as the player, and the hero's next mode. */
    public static final class PowerPlan {
        public final List<String> commands;
        public final int nextMode;

        PowerPlan(List<String> commands, int nextMode) {
            this.commands = commands;
            this.nextMode = nextMode;
        }
    }

    /** Formats a float as Rust's {@code Display} does for these values. */
    static String num(float f) {
        if (f == Math.rint(f)) return String.valueOf((long) f);
        return Float.toString(f);
    }

    static String effect(String id, int seconds, int amplifier) {
        return "effect give @s minecraft:" + id + " " + seconds + " " + amplifier + " true";
    }

    static String particle(String id, float dy, float spread, float speed, int count) {
        String s = num(spread);
        return "particle minecraft:" + id + " ~ ~" + num(dy) + " ~ " + s + " " + s + " " + s + " "
                + num(speed) + " " + count;
    }

    static String sound(String id, float pitch) {
        return "playsound minecraft:" + id + " player @a[distance=..32] ~ ~ ~ 1 " + num(pitch);
    }

    static String onHostiles(int radius, String cmd) {
        return "execute as @e[type=" + HOSTILE_TAG + ",distance=.." + radius + "] at @s run " + cmd;
    }

    static String nearestHostiles(int limit, int radius, String cmd) {
        return "execute as @e[type=" + HOSTILE_TAG + ",distance=.." + radius + ",limit=" + limit
                + ",sort=nearest] at @s run " + cmd;
    }

    /** The power of {@code hero}; {@code roll} is a random number from the caller. */
    public static PowerPlan powerPlan(Hero hero, HeroData data, UUID uuid, long roll) {
        int t = data.tier();
        boolean villain = data.standing() == HeroData.Standing.VILLAIN;
        if (hero.ignoresTrust()) t = Math.max(t, 1);
        int secs = 8 + 4 * t;
        String by = uuidString(uuid);
        List<String> c = new ArrayList<>();
        int nextMode = data.mode;
        long r = roll & 0xFFFF_FFFFL;

        switch (hero) {
            case NICE:
                c.add(effect("levitation", 1, 4));
                c.add(effect("slow_falling", secs + 4, 0));
                c.add(effect("speed", secs, t + 1));
                c.add(effect("strength", secs, t + 1));
                c.add(effect("jump_boost", secs, t + 1));
                c.add(effect("absorption", secs, t));
                c.add(effect("strength", 5, t + 3));
                c.add(effect("glowing", 5, 0));
                c.add(nearestHostiles(1, 5, "damage @s " + (6 + 3 * t) + " minecraft:player_attack by " + by));
                c.add(particle("end_rod", 0.5f, 0.6f, 0.08f, 40));
                c.add(sound("item.elytra.flying", 1.4f));
                c.add(new Msg("power.tobeherox.nice", "Nice takes to the sky, gauntlets gleaming!").tellraw("@s"));
                break;
            case LUCKY_CYAN: {
                c.add(effect("luck", secs * 2, t + 1));
                c.add(effect("absorption", secs, t + 1));
                c.add("effect give @a[distance=0.1..8] minecraft:luck " + secs + " " + t + " true");
                c.add("effect give @a[distance=0.1..8] minecraft:absorption " + secs + " " + t + " true");
                String arrow = "damage @s " + (5 + 2 * t) + " minecraft:arrow by " + by;
                c.add(nearestHostiles(1 + Math.min(t, 2), 16, arrow));
                c.add(onHostiles(24, "effect give @s minecraft:glowing 8 0 true"));
                c.add(particle("happy_villager", 1.0f, 0.8f, 0.1f, 30));
                c.add(particle("end_rod", 1.0f, 1.0f, 0.05f, 20));
                c.add(sound("block.amethyst_block.chime", 1.2f));
                c.add(new Msg("power.tobeherox.lucky_cyan", "Lucky Cyan's luck shines: every arrow finds its mark.")
                        .tellraw("@s"));
                break;
            }
            case QUEEN: {
                int radius = 8 + 2 * t;
                c.add(effect("levitation", 2, 1));
                c.add(effect("slow_falling", secs + 4, 0));
                c.add(effect("regeneration", secs, 0));
                c.add(effect("absorption", secs, (t + 1) * 2 - 1));
                c.add(effect("resistance", secs, Math.min(t, 2)));
                c.add(onHostiles(radius, "effect give @s minecraft:levitation 3 1 true"));
                c.add(onHostiles(radius, "effect give @s minecraft:slowness " + (3 + t) + " 6 true"));
                String spear = "damage @s " + (6 + 3 * t) + " minecraft:player_attack by " + by;
                c.add(nearestHostiles(1 + t, radius, spear));
                c.add(nearestHostiles(1 + t, radius, "particle minecraft:end_rod ~ ~0.1 ~ 0.8 0 0.8 0.02 25"));
                c.add(particle("wax_on", 1.0f, radius / 2.0f, 0.0f, 120));
                c.add(particle("end_rod", 1.0f, 1.2f, 0.02f, 30));
                c.add(sound("block.beacon.power_select", 1.0f));
                c.add(new Msg("power.tobeherox.queen", "Shield! Stop! In Queen's domain, her rules are law.")
                        .tellraw("@s"));
                break;
            }
            case GHOSTBLADE: {
                int damage = 6 + 3 * t;
                c.add(effect("speed", secs, t + 2));
                c.add(effect("jump_boost", secs, 1));
                c.add("effect clear @s minecraft:darkness");
                c.add(onHostiles(5 + t, "damage @s " + damage + " minecraft:player_attack by " + by));
                c.add(particle("sweep_attack", 1.0f, 2.5f, 0.0f, 12));
                c.add(particle("soul_fire_flame", 0.5f, 2.0f, 0.02f, 25));
                c.add(sound("entity.player.attack.sweep", 0.7f));
                c.add(new Msg("power.tobeherox.ghostblade", "Ghostblade strikes in silence.").tellraw("@s"));
                c.add("execute store result score @s " + OBJ_TMP
                        + " if entity @e[distance=0.1..6,type=!minecraft:item,type=!minecraft:experience_orb]");
                c.add("execute if score @s " + OBJ_TMP + " matches 6.. run effect give @s minecraft:nausea 6 0 true");
                c.add("execute if score @s " + OBJ_TMP + " matches 6.. run "
                        + new Msg("power.tobeherox.ghostblade.crowd", "Too many people... too much noise...")
                                .tellraw("@s"));
                break;
            }
            case DRAGON_BOY: {
                int[][] steps = {{40, 0}, {100, 1}, {200, 2}, {400, 3}};
                for (int[] step : steps) {
                    c.add("execute if score @s " + OBJ_DAMAGE + " matches " + step[0]
                            + ".. run effect give @s minecraft:strength " + secs + " " + step[1] + " true");
                }
                c.add(effect("fire_resistance", secs, 0));
                int base = 4 + 2 * t;
                int[] los = {0, 40, 100, 200, 400};
                int[] his = {39, 99, 199, 399, -1};
                for (int i = 0; i < los.length; i++) {
                    String range = his[i] < 0 ? los[i] + ".." : los[i] + ".." + his[i];
                    String strike = "damage @s " + Math.max(base, los[i] / 5) + " minecraft:dragon_breath by " + by;
                    c.add("execute if score @s " + OBJ_DAMAGE + " matches " + range + " run "
                            + onHostiles(6, strike));
                }
                c.add("execute if score @s " + OBJ_DAMAGE + " matches 400.. run effect give @s minecraft:resistance "
                        + secs + " 2 true");
                c.add("execute if score @s " + OBJ_DAMAGE + " matches 400.. run effect give @s minecraft:glowing "
                        + secs + " 0 true");
                c.add("scoreboard players set @s " + OBJ_DAMAGE + " 0");
                c.add("effect clear @s minecraft:darkness");
                c.add(particle("flame", 1.4f, 1.5f, 0.08f, 60));
                c.add(particle("large_smoke", 1.4f, 1.2f, 0.02f, 30));
                c.add(sound("entity.ender_dragon.growl", 1.3f));
                c.add(new Msg("power.tobeherox.dragon_boy", "Dragon Boy: all the pain returns twofold!")
                        .tellraw("@s"));
                break;
            }
            case LOLI:
                c.add(effect("resistance", secs, 1));
                c.add(effect("jump_boost", secs, 2));
                c.add(effect("slow_falling", secs, 0));
                c.add(effect("haste", secs, 1));
                c.add(effect("strength", secs, 1));
                c.add(effect("absorption", secs, 1));
                c.add("effect clear @s minecraft:darkness");
                c.add(nearestHostiles(1, 6, "damage @s " + (6 + 2 * t) + " minecraft:player_attack by " + by));
                c.add(nearestHostiles(1, 6, "effect give @s minecraft:levitation 1 2 true"));
                c.add(nearestHostiles(2, 16, "damage @s " + (4 + 2 * t) + " minecraft:player_explosion by " + by));
                c.add(nearestHostiles(2, 16, "effect give @s minecraft:slowness 4 6 true"));
                c.add(nearestHostiles(2, 16, "particle minecraft:explosion ~ ~1 ~ 0.2 0.2 0.2 0 3"));
                c.add(particle("crit", 1.0f, 0.7f, 0.2f, 40));
                c.add(particle("electric_spark", 1.0f, 0.7f, 0.1f, 30));
                c.add(sound("block.anvil.use", 1.6f));
                c.add(new Msg("power.tobeherox.loli", "Gecko armor online! Trust and Fear can't touch Loli.")
                        .tellraw("@s"));
                break;
            case JOHNNY:
                if (data.mode % 2 == 0) {
                    String owner = uuidIntArray(uuid);
                    for (int i = 0; i < 1 + Math.min(t, 2); i++) {
                        c.add("summon minecraft:wolf ~ ~ ~ {Owner:" + owner + "}");
                    }
                    c.add(nearestHostiles(1, 12, "damage @s " + (4 + t) + " minecraft:player_attack by " + by));
                    c.add(onHostiles(6, "effect give @s minecraft:blindness 4 0 true"));
                    c.add(effect("regeneration", secs, 0));
                    c.add(particle("note", 1.5f, 1.0f, 1.0f, 15));
                    c.add(sound("entity.wolf.ambient", 1.2f));
                    c.add(new Msg("power.tobeherox.johnny.little",
                            "Little Johnny calls his animal friends and throws his boomerang!").tellraw("@s"));
                } else {
                    c.add(effect("strength", secs, t + 1));
                    c.add(effect("resistance", secs, 1));
                    c.add(effect("speed", secs, 0));
                    c.add("effect clear @s minecraft:darkness");
                    if (r % 4 == 0) {
                        c.add(effect("nausea", 8, 0));
                        c.add(effect("hunger", 10, 1));
                        c.add(new Msg("power.tobeherox.johnny.lost", "Big Johnny is losing control!")
                                .tellraw("@s"));
                    } else {
                        c.add(new Msg("power.tobeherox.johnny.big", "Big Johnny unleashes the monster!")
                                .tellraw("@s"));
                    }
                    c.add(particle("angry_villager", 1.5f, 0.6f, 0.1f, 10));
                    c.add(sound("entity.ravager.roar", 1.0f));
                }
                nextMode = (data.mode + 1) % 2;
                break;
            case AHU:
                switch (data.mode % 3) {
                    case 0:
                        c.add(effect("speed", secs, t + 2));
                        c.add(effect("jump_boost", secs, 2));
                        c.add(effect("slow_falling", secs, 0));
                        c.add(nearestHostiles(1, 10, "damage @s " + (4 + t) + " minecraft:player_attack by " + by));
                        c.add(new Msg("power.tobeherox.ahu.acrobat", "Ahu, the acrobat persona!").tellraw("@s"));
                        break;
                    case 1:
                        c.add(effect("strength", secs, t + 1));
                        c.add(effect("resistance", secs, 0));
                        c.add(nearestHostiles(2, 4, "damage @s " + (5 + 2 * t) + " minecraft:player_attack by " + by));
                        c.add(new Msg("power.tobeherox.ahu.karate", "Ahu, the karate persona!").tellraw("@s"));
                        break;
                    default:
                        c.add(effect("fire_resistance", secs, 0));
                        c.add(onHostiles(7, "damage @s " + (4 + 2 * t) + " minecraft:in_fire by " + by));
                        c.add(particle("flame", 1.0f, 1.5f, 0.1f, 60));
                        c.add(new Msg("power.tobeherox.ahu.fire", "Ahu, the fire-breather persona!")
                                .tellraw("@s"));
                }
                c.add(sound("entity.wolf.ambient", 0.9f));
                c.add(particle("poof", 0.8f, 0.6f, 0.05f, 20));
                nextMode = (data.mode + 1) % 3;
                break;
            case X:
                c.add(nearestHostiles(3, 8, "damage @s " + (20 + 10 * t) + " minecraft:player_attack by " + by));
                c.add(nearestHostiles(3, 8, "effect give @s minecraft:slowness 5 4 true"));
                c.add("execute anchored eyes run tp @s ^ ^ ^12");
                c.add(effect("regeneration", secs, 2));
                c.add(effect("strength", secs, 2));
                c.add(effect("resistance", secs, 1));
                c.add(effect("speed", secs, 1));
                c.add("effect clear @s minecraft:nausea");
                c.add(onHostiles(16, "effect give @s minecraft:glowing 15 0 true"));
                c.add(onHostiles(16, "effect give @s minecraft:weakness 15 1 true"));
                c.add(particle("totem_of_undying", 1.0f, 1.0f, 0.5f, 80));
                c.add(sound("block.beacon.activate", 1.5f));
                c.add(new Msg("power.tobeherox.x", "Ideogenesis: with a snap, X rewrites reality.").tellraw("@s"));
                break;
        }

        if (villain) {
            c.add("effect give @a[distance=0.1..12] minecraft:darkness 6 0 true");
            c.add(particle("smoke", 1.0f, 1.5f, 0.02f, 40));
            c.add(new Msg("power.tobeherox.villain", "Your power feeds on Fear. Those around you tremble.")
                    .tellraw("@s"));
        }
        return new PowerPlan(c, nextMode);
    }

    /** Commands run as a player once a second; {@code rank} is 0-based or -1. */
    public static List<String> secondCommands(HeroData data, int rank, String name) {
        List<String> c = new ArrayList<>();
        c.add("scoreboard players set " + name + " " + OBJ_TRUST + " " + data.trust);
        c.add(statusLine(data, rank).titleActionbar("@s"));
        if (data.hero == Hero.DRAGON_BOY) {
            c.add("execute if score @s " + OBJ_DAMAGE
                    + " matches 200.. run effect give @s minecraft:strength 5 1 true");
        }
        if (data.hero == Hero.X && rank != 0) {
            c.add(new Msg("msg.tobeherox.lost_x", "You are no longer #1. The title X passes on.").tellraw("@s"));
        }
        return c;
    }

    public static String publicWatchCommand() {
        return "execute if entity @e[type=minecraft:villager,distance=..24]";
    }

    public static Msg statusLine(HeroData data, int rank) {
        String hero = data.hero == null ? "-" : data.hero.displayName();
        String r = rank < 0 ? "-" : "#" + (rank + 1);
        if (data.standing() == HeroData.Standing.VILLAIN) {
            return new Msg("hud.tobeherox.villain", "☠ Fear %s · Trust %s · %s")
                    .arg(data.fear).arg(data.trust).arg(hero).color("dark_red");
        }
        return new Msg("hud.tobeherox.hero", "✦ Trust %s · %s · %s")
                .arg(data.trust).arg(r).arg(hero).color("aqua");
    }

    public static String giveCommand(String item) {
        return "give @s " + item + " 1";
    }
}
