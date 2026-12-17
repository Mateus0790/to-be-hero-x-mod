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
    public static final String OBJ_TIMER = "herox_timer";
    public static final String PAPER_WORLD = "tobeherox:paper_world";
    public static final String TESSERACT = "tobeherox:tesseract";
    public static final String PROJECTILE_TAG = "#tobeherox:projectile";
    public static final String MATTER_TAG = "#tobeherox:matter";
    public static final String IMAGE_TAG = "#tobeherox:image";
    public static final String[] X_ABILITIES = {
        "shadow", "paper", "coin", "energy", "matter", "image", "teleport", "form2d", "prison", "battlespace",
        "world2d", "tesseract",
    };
    private static final int[] X_COOLDOWNS = {20, 15, 8, 12, 20, 60, 5, 15, 30, 40, 5, 90};
    private static final int X_2D_SECONDS = 20;
    private static final int X_4D_SECONDS = 15;
    private static final String PAPER_NBT = "{Tags:[\"herox_fx\",\"herox_paper\",\"herox_new_fx\"],block_state:{Name:\"minecraft:white_concrete\"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1f,2f,0.05f]}}";
    private static final String FOLDED_NBT = "{start_interpolation:0,interpolation_duration:10,transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1f,1f,0.05f]}}";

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
        c.add("scoreboard objectives add " + OBJ_TIMER + " dummy");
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
                xPower(t, data.mode, by, c);
                break;
        }

        if (villain && hero != Hero.X) {
            c.add("effect give @a[distance=0.1..12] minecraft:darkness 6 0 true");
            c.add(particle("smoke", 1.0f, 1.5f, 0.02f, 40));
            c.add(new Msg("power.tobeherox.villain", "Your power feeds on Fear. Those around you tremble.")
                    .tellraw("@s"));
        }
        return new PowerPlan(c, nextMode);
    }

    public static int xAbility(int mode) {
        return Math.floorMod(mode, X_ABILITIES.length);
    }

    public static Msg xAbilityMsg(int index) {
        String key;
        String text;
        switch (index % X_ABILITIES.length) {
            case 0: key = "ability.tobeherox.x.shadow"; text = "X power 1/12: Shadow. Sneak + use the emblem to change."; break;
            case 1: key = "ability.tobeherox.x.paper"; text = "X power 2/12: Paper. Sneak + use the emblem to change."; break;
            case 2: key = "ability.tobeherox.x.coin"; text = "X power 3/12: Coin trickshot. Sneak + use the emblem to change."; break;
            case 3: key = "ability.tobeherox.x.energy"; text = "X power 4/12: Energy conversion. Sneak + use the emblem to change."; break;
            case 4: key = "ability.tobeherox.x.matter"; text = "X power 5/12: Matter into a sword. Sneak + use the emblem to change."; break;
            case 5: key = "ability.tobeherox.x.image"; text = "X power 6/12: Image manifestation. Sneak + use the emblem to change."; break;
            case 6: key = "ability.tobeherox.x.teleport"; text = "X power 7/12: Teleport. Sneak + use the emblem to change."; break;
            case 7: key = "ability.tobeherox.x.form2d"; text = "X power 8/12: 2D form. Sneak + use the emblem to change."; break;
            case 8: key = "ability.tobeherox.x.prison"; text = "X power 9/12: 2D prison. Sneak + use the emblem to change."; break;
            case 9: key = "ability.tobeherox.x.battlespace"; text = "X power 10/12: Battlespace. Sneak + use the emblem to change."; break;
            case 10: key = "ability.tobeherox.x.world2d"; text = "X power 11/12: 2D world. Sneak + use the emblem to change."; break;
            default: key = "ability.tobeherox.x.tesseract"; text = "X power 12/12: 4D tesseract. Sneak + use the emblem to change.";
        }
        return new Msg(key, text).color("white");
    }

    public static int powerCooldownSeconds(Hero hero, int mode) {
        return hero == Hero.X ? X_COOLDOWNS[xAbility(mode)] : hero.cooldownSeconds();
    }

    public static String sneakingCommand() {
        return "execute if entity @s[predicate=tobeherox:sneaking]";
    }

    /** Sneak + use: X selects his next ability (no cooldown); null for every other hero. */
    public static PowerPlan selectPlan(Hero hero, HeroData data) {
        if (hero != Hero.X) return null;
        int next = (xAbility(data.mode) + 1) % X_ABILITIES.length;
        List<String> c = new ArrayList<>();
        c.add(xAbilityMsg(next).tellraw("@s"));
        c.add("playsound minecraft:ui.button.click player @s ~ ~ ~ 0.6 1.6");
        return new PowerPlan(c, next);
    }

    static List<String> xLeave2d() {
        String gate = "@e[type=minecraft:marker,tag=herox_gate,limit=1]";
        List<String> c = new ArrayList<>();
        c.add("as @a[tag=herox_in2d] at @s if dimension " + PAPER_WORLD + " at " + gate
                + " unless dimension minecraft:the_nether positioned as @s run spreadplayers ~ ~ 0 1 false @s");
        c.add("as @a[tag=herox_in2d] at @s if dimension " + PAPER_WORLD + " at " + gate
                + " if dimension minecraft:the_nether positioned as @s run spreadplayers ~ ~ 0 1 under 120 false @s");
        c.add("as @a[tag=herox_in2d] at @s if dimension " + PAPER_WORLD + " at " + gate + " run tp @s ~ ~ ~");
        c.add("at @e[type=minecraft:marker,tag=herox_gate] run forceload remove ~ ~");
        c.add("run kill @e[type=minecraft:marker,tag=herox_gate]");
        c.add("run tag @a[tag=herox_in2d] remove herox_in2d");
        return c;
    }

    private static String say(Msg m) {
        return m.tellraw("@s");
    }

    static void xPower(int t, int mode, String by, List<String> c) {
        int secs = 8 + 4 * t;
        c.add("playsound minecraft:block.note_block.hat player @a[distance=..32] ~ ~ ~ 1 2");
        c.add("effect give @s minecraft:speed " + secs + " 1 true");
        c.add("effect clear @s minecraft:nausea");
        String yes = "execute if score @s " + OBJ_TMP + " matches 1..";
        String no = "execute if score @s " + OBJ_TMP + " matches 0";
        int ability = xAbility(mode);
        switch (ability) {
            case 0: {
                int n = 1 + t;
                c.add(nearestHostiles(n, 10, "particle minecraft:squid_ink ~ ~0.1 ~ 0.6 0 0.6 0 40"));
                c.add(nearestHostiles(n, 10, "damage @s " + (30 + 15 * t) + " minecraft:player_attack by " + by));
                c.add(sound("entity.player.attack.knockback", 0.6f));
                c.add(say(new Msg("power.tobeherox.x.shadow", "Shadow: with a snap, X flattens his enemies into the ground.")));
                break;
            }
            case 1:
                c.add(nearestHostiles(2 + t, 10, "tag @s add herox_new"));
                c.add("execute as @e[tag=herox_new] at @s run summon minecraft:block_display ~-0.5 ~ ~ " + PAPER_NBT);
                c.add("execute as @e[tag=herox_new] run data merge entity @s {NoAI:1b}");
                c.add("effect give @e[tag=herox_new] minecraft:invisibility 6 0 true");
                c.add("scoreboard players set @e[tag=herox_new] " + OBJ_TIMER + " 6");
                c.add("scoreboard players set @e[tag=herox_new_fx] " + OBJ_TIMER + " 6");
                c.add("execute as @e[tag=herox_new] run damage @s " + (4 + 2 * t) + " minecraft:player_attack by " + by);
                c.add("tag @e[tag=herox_new] add herox_folded");
                c.add("tag @e[tag=herox_new] remove herox_new");
                c.add("tag @e[tag=herox_new_fx] remove herox_new_fx");
                c.add(sound("item.book.page_turn", 0.8f));
                c.add(say(new Msg("power.tobeherox.x.paper", "Paper: with a snap, X's enemies are folded like paper.")));
                break;
            case 2: {
                int n = 2 + t;
                c.add(nearestHostiles(n, 24, "particle minecraft:electric_spark ~ ~1 ~ 0.3 0.3 0.3 0.1 15"));
                c.add(nearestHostiles(n, 24, "damage @s " + (10 + 5 * t) + " minecraft:thrown by " + by));
                c.add(nearestHostiles(n, 24, "effect give @s minecraft:levitation 1 7 true"));
                c.add(sound("entity.experience_orb.pickup", 0.6f));
                c.add(say(new Msg("power.tobeherox.x.coin", "Coin trickshot: a perfectly calculated ricochet, full of force.")));
                break;
            }
            case 3: {
                String back = "damage @s " + (10 + 5 * t) + " minecraft:magic by " + by;
                c.add("execute as @e[type=" + PROJECTILE_TAG + ",distance=..12] on origin if entity @s[type=" + HOSTILE_TAG + "] run " + back);
                c.add("execute at @e[type=" + PROJECTILE_TAG + ",distance=..12] run particle minecraft:electric_spark ~ ~ ~ 0.2 0.2 0.2 0.05 8");
                c.add("kill @e[type=" + PROJECTILE_TAG + ",distance=..12]");
                c.add("effect give @s minecraft:absorption " + secs + " " + (t + 2) + " true");
                c.add("effect give @s minecraft:resistance " + secs + " 2 true");
                c.add("particle minecraft:enchanted_hit ~ ~1 ~ 0.8 0.8 0.8 0.1 40");
                c.add(sound("block.beacon.power_select", 1.6f));
                c.add(say(new Msg("power.tobeherox.x.energy", "Energy conversion: shots become cans, a coin becomes a shield.")));
                break;
            }
            case 4:
                c.add("execute store result score @s " + OBJ_TMP + " if entity @e[type=" + MATTER_TAG + ",distance=..8]");
                c.add(yes + " at @e[type=" + MATTER_TAG + ",distance=..8,limit=1,sort=nearest] run particle minecraft:poof ~ ~0.5 ~ 0.4 0.4 0.4 0.02 30");
                c.add(yes + " run kill @e[type=" + MATTER_TAG + ",distance=..8,limit=1,sort=nearest]");
                c.add(yes + " run give @s minecraft:iron_sword 1");
                c.add(yes + " run " + say(new Msg("power.tobeherox.x.matter", "Matter: with a snap, the vehicle becomes a sword.")));
                c.add(no + " run " + say(new Msg("power.tobeherox.x.no_matter", "Nothing to reshape: bring a minecart or a boat within 8 blocks.")));
                c.add(sound("block.anvil.use", 1.2f));
                break;
            case 5:
                c.add("execute store result score @s " + OBJ_TMP + " if entity @e[type=" + IMAGE_TAG + ",distance=..16]");
                c.add(yes + " at @e[type=" + IMAGE_TAG + ",distance=..16,limit=1,sort=nearest] run particle minecraft:end_rod ~ ~ ~ 0.5 0.5 0.5 0.05 40");
                c.add(yes + " run summon minecraft:horse ~ ~ ~ {Tame:1b,Tags:[\"herox_new\"]}");
                c.add(yes + " run effect give @e[type=minecraft:horse,tag=herox_new] minecraft:speed 600 2 true");
                c.add(yes + " run effect give @e[type=minecraft:horse,tag=herox_new] minecraft:jump_boost 600 1 true");
                c.add(yes + " unless entity @s[nbt={Inventory:[{id:\"minecraft:saddle\"}]}] run give @s minecraft:saddle 1");
                c.add("tag @e[type=minecraft:horse,tag=herox_new] remove herox_new");
                c.add(yes + " run " + say(new Msg("power.tobeherox.x.image", "Image manifestation: a Thundersteed leaps out of the picture.")));
                c.add(no + " run " + say(new Msg("power.tobeherox.x.no_image", "No image to pull from: stand within 16 blocks of a painting or an item frame.")));
                c.add(sound("entity.horse.gallop", 1.0f));
                break;
            case 6:
                c.add("tag @a[distance=0.1..6] add herox_with");
                c.add(onHostiles(6, "tp @s ~ ~15 ~"));
                c.add("particle minecraft:reverse_portal ~ ~1 ~ 0.5 1 0.5 0.1 60");
                c.add("execute anchored eyes positioned ^ ^ ^16 run tp @a[tag=herox_with] ~ ~ ~");
                c.add("execute anchored eyes run tp @s ^ ^ ^16");
                c.add("tag @a[tag=herox_with] remove herox_with");
                c.add("particle minecraft:reverse_portal ~ ~1 ~ 0.5 1 0.5 0.1 60");
                c.add(sound("entity.enderman.teleport", 1.2f));
                c.add(say(new Msg("power.tobeherox.x.teleport", "Teleport: with a snap, X is somewhere else, and so are his friends.")));
                break;
            case 7: {
                int d = 6 + 2 * t;
                c.add("effect give @s minecraft:invisibility " + d + " 0 true");
                c.add("effect give @s minecraft:resistance " + d + " 4 true");
                c.add("effect give @s minecraft:speed " + d + " 2 true");
                c.add("particle minecraft:squid_ink ~ ~1 ~ 0.4 1 0.4 0 30");
                c.add(sound("entity.illusioner.mirror_move", 1.4f));
                c.add(say(new Msg("power.tobeherox.x.form2d", "2D form: X becomes a picture on the wall. Nothing can touch him.")));
                break;
            }
            case 8:
            case 9:
            case 11: {
                String kind = ability == 8 ? "herox_prison" : ability == 9 ? "herox_battle" : "herox_4d";
                int timer = ability == 11 ? X_4D_SECONDS : X_2D_SECONDS;
                c.add("execute store result score @s " + OBJ_TMP + " if entity @e[type=minecraft:marker,tag=herox_home]");
                c.add(yes + " run " + say(new Msg("power.tobeherox.x.busy", "A dimension is already open. Wait for it to close.")));
                c.add(no + " run forceload add ~ ~");
                c.add(no + " run summon minecraft:marker ~ ~ ~ {Tags:[\"herox_home\",\"" + kind + "\",\"herox_new\"]}");
                c.add(no + " run scoreboard players set @e[type=minecraft:marker,tag=herox_new] " + OBJ_TIMER + " " + timer);
                c.add(no + " run tag @e[type=minecraft:marker,tag=herox_new] remove herox_new");
                int n = 2 + t;
                if (ability == 8) {
                    c.add(no + " in " + PAPER_WORLD + " run forceload add ~-13 ~-13 ~13 ~13");
                    c.add(no + " as @e[type=" + HOSTILE_TAG + ",distance=..12,limit=" + n + ",sort=nearest] run tag @s add herox_away");
                    c.add(no + " at @e[tag=herox_away] run particle minecraft:squid_ink ~ ~0.5 ~ 0.5 0.5 0.5 0 20");
                    c.add(no + " run effect give @e[tag=herox_away] minecraft:slowness 3 6 true");
                    c.add(no + " run " + say(new Msg("power.tobeherox.x.prison", "2D prison: X's enemies are trapped in a flat world for 20 s.")));
                } else if (ability == 9) {
                    c.add(no + " in " + PAPER_WORLD + " run forceload add ~-13 ~-13 ~13 ~13");
                    c.add(no + " as @e[type=" + HOSTILE_TAG + ",distance=..12,limit=" + n + ",sort=nearest] run tag @s add herox_away");
                    c.add(no + " run tag @s add herox_away");
                    c.add(no + " as @e[tag=herox_away] at @s in " + PAPER_WORLD + " run tp @s ~ -62 ~");
                    c.add(no + " run " + say(new Msg("power.tobeherox.x.battlespace", "Battlespace: the fight moves into a 2D arena. The world outside is spared.")));
                } else {
                    c.add(no + " in " + TESSERACT + " run forceload add ~-7 ~-7 ~7 ~7");
                    c.add(no + " run effect give @e[type=" + HOSTILE_TAG + ",distance=..96] minecraft:glowing 40 0 true");
                    c.add(no + " run effect give @a[distance=0.1..96] minecraft:glowing 40 0 true");
                    c.add(no + " run effect give @s minecraft:night_vision 40 0 true");
                    c.add(no + " run tag @a[distance=..6] add herox_away");
                    c.add(no + " run " + say(new Msg("power.tobeherox.x.tesseract", "4D tesseract: X sees the past and the present, and opens the 4th dimension.")));
                }
                c.add(sound("block.end_portal.spawn", 1.6f));
                break;
            }
            default:
                c.add("execute store success score @s " + OBJ_TMP + " if dimension " + PAPER_WORLD);
                for (String line : xLeave2d()) c.add("execute if score @s " + OBJ_TMP + " matches 1 " + line);
                c.add(yes + " run " + say(new Msg("power.tobeherox.x.world3d", "3D again: with a snap, the world regains its depth.")));
                c.add(no + " at @e[type=minecraft:marker,tag=herox_gate] run forceload remove ~ ~");
                c.add(no + " run kill @e[type=minecraft:marker,tag=herox_gate]");
                c.add(no + " run forceload add ~ ~");
                c.add(no + " run summon minecraft:marker ~ ~ ~ {Tags:[\"herox_gate\"]}");
                c.add(no + " run tag @a[distance=..6] add herox_in2d");
                c.add(no + " as @a[tag=herox_in2d] at @s in " + PAPER_WORLD + " run tp @s ~ -62 ~");
                c.add(no + " run " + say(new Msg("power.tobeherox.x.world2d", "2D world: with a snap, the world goes flat. Snap again to return.")));
                c.add(sound("block.portal.travel", 2.0f));
        }
    }

    /** Commands run once a second by the server (not as a player): X's timed powers. */
    public static List<String> worldSecondCommands() {
        String home0 = "@e[type=minecraft:marker,tag=herox_home,scores={" + OBJ_TIMER + "=0}]";
        String open4d = "execute as @e[type=minecraft:marker,tag=herox_4d,scores={" + OBJ_TIMER + "=" + (X_4D_SECONDS - 2) + "}] at @s in " + TESSERACT + " run";
        List<String> c = new ArrayList<>();
        c.add("scoreboard players remove @e[scores={" + OBJ_TIMER + "=1..}] " + OBJ_TIMER + " 1");
        c.add("execute as @e[type=minecraft:block_display,tag=herox_paper,scores={" + OBJ_TIMER + "=5}] run data merge entity @s " + FOLDED_NBT);
        c.add("execute as @e[tag=herox_folded,scores={" + OBJ_TIMER + "=0}] run data merge entity @s {NoAI:0b}");
        c.add("effect clear @e[tag=herox_folded,scores={" + OBJ_TIMER + "=0}] minecraft:invisibility");
        c.add("tag @e[tag=herox_folded,scores={" + OBJ_TIMER + "=0}] remove herox_folded");
        c.add("kill @e[type=minecraft:block_display,tag=herox_fx,scores={" + OBJ_TIMER + "=0}]");
        c.add("execute as @e[type=minecraft:marker,tag=herox_battle,scores={" + OBJ_TIMER + "=" + (X_2D_SECONDS - 2) + "}] at @s in " + PAPER_WORLD + " run fill ~-13 -63 ~-13 ~13 -58 ~13 minecraft:white_concrete hollow");
        c.add("execute as @e[type=minecraft:marker,tag=herox_prison,scores={" + OBJ_TIMER + "=" + (X_2D_SECONDS - 2) + "}] as @e[tag=herox_away] at @s in " + PAPER_WORLD + " run tp @s ~ -62 ~");
        c.add(open4d + " fill ~-7 98 ~-7 ~7 112 ~7 minecraft:tinted_glass outline");
        c.add(open4d + " fill ~-5 99 ~-5 ~5 99 ~5 minecraft:glass");
        c.add(open4d + " fill ~-2 104 ~-2 ~2 108 ~2 minecraft:glass outline");
        c.add(open4d + " fill ~-1 108 ~-6 ~1 110 ~-4 minecraft:black_concrete");
        c.add(open4d + " setblock ~4 101 ~3 minecraft:tinted_glass");
        c.add(open4d + " setblock ~-4 102 ~-3 minecraft:glass");
        c.add(open4d + " setblock ~3 105 ~-4 minecraft:tinted_glass");
        c.add(open4d + " setblock ~-5 104 ~2 minecraft:glass");
        c.add(open4d + " setblock ~5 106 ~-1 minecraft:tinted_glass");
        c.add(open4d + " setblock ~-3 101 ~5 minecraft:glass");
        c.add(open4d + " tp @e[tag=herox_away] ~ 100 ~");
        c.add("execute as @e[type=minecraft:marker,tag=herox_4d,scores={" + OBJ_TIMER + "=1.." + (X_4D_SECONDS - 3) + "}] at @s in " + TESSERACT + " run particle minecraft:reverse_portal ~ 109 ~-5 1.5 1.5 1.5 0.05 60");
        c.add("execute as @e[type=minecraft:marker,tag=herox_4d,scores={" + OBJ_TIMER + "=0}] run time add 6000");
        c.add("execute if entity " + home0 + " run " + new Msg("msg.tobeherox.x.closed", "The dimension closes. Back to the 3D world.").tellraw("@a[tag=herox_away]"));
        c.add("execute as " + home0 + " at @s run tp @e[tag=herox_away] ~ ~ ~");
        c.add("execute as @e[type=minecraft:marker,tag=herox_battle,scores={" + OBJ_TIMER + "=0}] at @s in " + PAPER_WORLD + " run fill ~-13 -62 ~-13 ~13 -58 ~13 minecraft:air");
        c.add("execute as @e[type=minecraft:marker,tag=herox_4d,scores={" + OBJ_TIMER + "=0}] at @s in " + TESSERACT + " run fill ~-7 98 ~-7 ~7 112 ~7 minecraft:air");
        c.add("execute as @e[type=minecraft:marker,tag=herox_4d,scores={" + OBJ_TIMER + "=0}] at @s in " + TESSERACT + " run forceload remove ~-7 ~-7 ~7 ~7");
        c.add("execute as @e[type=minecraft:marker,tag=herox_home,tag=!herox_4d,scores={" + OBJ_TIMER + "=0}] at @s in " + PAPER_WORLD + " run forceload remove ~-13 ~-13 ~13 ~13");
        c.add("execute as " + home0 + " at @s run forceload remove ~ ~");
        c.add("execute if entity " + home0 + " run tag @e[tag=herox_away] remove herox_away");
        c.add("kill " + home0);
        c.add("execute in " + PAPER_WORLD + " as @a[distance=0..,tag=!herox_away,tag=!herox_in2d] in minecraft:overworld run spreadplayers 0 0 0 10 false @s");
        c.add("execute in " + TESSERACT + " as @a[distance=0..,tag=!herox_away] in minecraft:overworld run spreadplayers 0 0 0 10 false @s");
        return c;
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
        if (data.hero == Hero.X && (rank != 0 || data.trust < X_TRUST)) {
            c.add(new Msg("msg.tobeherox.lost_x", "You are no longer #1. The title X passes on.").tellraw("@s"));
            for (String line : xLeave2d()) c.add("execute " + line);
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
