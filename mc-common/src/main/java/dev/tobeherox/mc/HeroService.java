package dev.tobeherox.mc;

import dev.tobeherox.core.Hero;
import dev.tobeherox.core.HeroData;
import dev.tobeherox.core.Msg;
import dev.tobeherox.core.Rules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;

/**
 * The game side of the mod on Java Edition (NeoForge and Forge share this file): saved data,
 * powers, kills, the once-a-second update and the crown of X. The rules are {@link Rules}, the
 * same as the Horizon mod's.
 *
 * <p>Only Minecraft APIs that are identical in 1.20.1 and 1.21.1 are used here.
 */
public final class HeroService {
    private HeroService() {}

    /** The key of the mod's compound in the player's persistent data. */
    public static final String KEY = "tobeherox";

    private static final Map<UUID, Long> READY_AT = new HashMap<>();
    private static final Random RANDOM = new Random();
    private static long ticks = 0;
    private static boolean setUp = false;
    private static String crowned = null;

    // --- saved data ------------------------------------------------------------------------

    public static HeroData load(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(KEY)) return new HeroData();
        CompoundTag tag = root.getCompound(KEY);
        return new HeroData(tag.getInt("trust"), tag.getInt("fear"), Hero.fromIndex(tag.getInt("hero")),
                tag.getInt("mode"));
    }

    public static void save(ServerPlayer player, HeroData data) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("trust", data.trust);
        tag.putInt("fear", data.fear);
        tag.putInt("hero", data.hero == null ? 0 : data.hero.index());
        tag.putInt("mode", data.mode);
        player.getPersistentData().put(KEY, tag);
    }

    /** Carries the data to the respawned player (call from the platform's clone event). */
    public static void copyOnRespawn(ServerPlayer original, ServerPlayer respawned) {
        CompoundTag old = original.getPersistentData();
        if (old.contains(KEY)) respawned.getPersistentData().put(KEY, old.getCompound(KEY).copy());
    }

    // --- running commands ------------------------------------------------------------------

    private static CommandSourceStack source(ServerPlayer player) {
        return player.createCommandSourceStack().withSuppressedOutput().withPermission(2);
    }

    /** Runs {@code line} as the player, silently, with game-master permission. */
    public static void runAs(ServerPlayer player, String line) {
        MinecraftServer server = player.getServer();
        if (server != null) server.getCommands().performPrefixedCommand(source(player), line);
    }

    public static void tell(ServerPlayer player, Msg msg) {
        runAs(player, msg.tellraw("@s"));
    }

    private static void broadcast(MinecraftServer server, Msg msg) {
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(), msg.tellraw("@a"));
    }

    // --- ranking ---------------------------------------------------------------------------

    public static List<Rules.Entry<ServerPlayer>> ranked(MinecraftServer server) {
        List<Rules.Entry<ServerPlayer>> entries = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            entries.add(new Rules.Entry<>(p.getGameProfile().getName(), load(p).trust, p));
        }
        return Rules.ranking(entries);
    }

    private static int rankOf(List<Rules.Entry<ServerPlayer>> ranked, ServerPlayer player) {
        for (int i = 0; i < ranked.size(); i++) {
            if (ranked.get(i).value.getUUID().equals(player.getUUID())) return i;
        }
        return -1;
    }

    private static boolean isX(List<Rules.Entry<ServerPlayer>> ranked, ServerPlayer player) {
        Rules.Entry<ServerPlayer> top = Rules.crowned(ranked);
        return top != null && top.value.getUUID().equals(player.getUUID());
    }

    // --- powers ----------------------------------------------------------------------------

    static Msg chosenMessage(Hero hero) {
        return new Msg("msg.tobeherox.chosen", "You are now %s. The public is watching: earn their Trust.")
                .arg(hero.displayName()).color(hero.color());
    }

    /** Uses the player's power; {@code emblem} is the emblem used, or null for the command. */
    public static void usePower(ServerPlayer player, Hero emblem) {
        HeroData data = load(player);
        if (data.hero == null && emblem != null && emblem != Hero.X) {
            data.hero = emblem;
            data.mode = 0;
            save(player, data);
            tell(player, chosenMessage(emblem));
        }
        if (emblem != null && data.hero != null && emblem != data.hero) {
            tell(player, new Msg("msg.tobeherox.wrong_emblem", "That is %s's emblem. The public knows you as %s.")
                    .arg(emblem.displayName()).arg(data.hero.displayName()));
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) return;
        HeroData.Refusal refusal = data.canUsePower(isX(ranked(server), player));
        if (refusal != null) {
            tell(player, refusal.message().color("red"));
            return;
        }
        // Sneak + use: X picks his next ability instead of using one (no cooldown).
        if (player.isShiftKeyDown()) {
            Rules.PowerPlan select = Rules.selectPlan(data.hero, data);
            if (select != null) {
                for (String line : select.commands) runAs(player, line);
                data.mode = select.nextMode;
                save(player, data);
                return;
            }
        }
        long ready = READY_AT.getOrDefault(player.getUUID(), 0L);
        if (ticks < ready) {
            long left = (ready - ticks + 19) / 20;
            tell(player, new Msg("msg.tobeherox.cooldown", "Your power returns in %s s.").arg(left).color("red"));
            return;
        }
        int usedMode = data.mode;
        Rules.PowerPlan plan = Rules.powerPlan(data.hero, data, player.getUUID(), RANDOM.nextInt() & 0xFFFFFFFFL);
        for (String line : plan.commands) runAs(player, line);
        if (plan.nextMode != data.mode) {
            data.mode = plan.nextMode;
            save(player, data);
        }
        READY_AT.put(player.getUUID(), ticks + Rules.powerCooldownSeconds(data.hero, usedMode) * 20L);
    }

    // --- commands --------------------------------------------------------------------------

    public static void status(ServerPlayer player) {
        HeroData data = load(player);
        MinecraftServer server = player.getServer();
        int rank = server == null ? -1 : rankOf(ranked(server), player);
        Msg standing;
        switch (data.standing()) {
            case VILLAIN: standing = new Msg("standing.tobeherox.villain", "Villain"); break;
            case POWERLESS: standing = new Msg("standing.tobeherox.powerless", "Powerless"); break;
            default: standing = new Msg("standing.tobeherox.hero", "Hero");
        }
        tell(player, new Msg("msg.tobeherox.status", "Hero: %s · Trust: %s · Fear: %s · Rank: %s · %s · %s")
                .arg(data.hero == null ? "-" : data.hero.displayName())
                .arg(data.trust)
                .arg(data.fear)
                .arg(rank < 0 ? "-" : "#" + (rank + 1))
                .arg(standing.plain())
                .arg(Rules.tierName(data.tier()).plain())
                .color("aqua"));
    }

    public static void ranking(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        List<Rules.Entry<ServerPlayer>> ranked = ranked(server);
        tell(player, new Msg("msg.tobeherox.ranking", "— Hero Ranking —").color("gold"));
        Rules.Entry<ServerPlayer> top = Rules.crowned(ranked);
        for (int i = 0; i < Math.min(10, ranked.size()); i++) {
            Rules.Entry<ServerPlayer> e = ranked.get(i);
            Hero hero = load(e.value).hero;
            tell(player, new Msg("msg.tobeherox.ranking_line", "#%s %s%s · %s · Trust %s")
                    .arg(i + 1).arg(e.name).arg(e == top ? " [X]" : "")
                    .arg(hero == null ? "-" : hero.displayName()).arg(e.trust));
        }
    }

    public static void help(ServerPlayer player) {
        StringBuilder heroes = new StringBuilder();
        for (Hero h : Hero.values()) {
            if (heroes.length() > 0) heroes.append(", ");
            heroes.append(h.id());
        }
        tell(player, new Msg("msg.tobeherox.help.title", "To Be Hero X — your power is the public's Trust.").color("gold"));
        tell(player, new Msg("msg.tobeherox.help.choose", "/herox choose <hero>: become a hero (%s).").arg(heroes));
        tell(player, new Msg("msg.tobeherox.help.power", "/herox power, or right-click your emblem: use your power."));
        tell(player, new Msg("msg.tobeherox.help.status", "/herox status · /herox ranking: your Trust and the Hero Ranking."));
        tell(player, new Msg("msg.tobeherox.help.rules",
                "Defeat monsters to gain Trust; villagers watching you add more. Hurting people breeds Fear and makes you a villain."));
    }

    public static void choose(ServerPlayer player, String word) {
        Hero hero = Hero.parse(word);
        if (hero == null) {
            tell(player, new Msg("msg.tobeherox.unknown_hero", "No hero is called %s.").arg(word).color("red"));
            return;
        }
        MinecraftServer server = player.getServer();
        if (hero == Hero.X && (server == null || !isX(ranked(server), player))) {
            tell(player, HeroData.Refusal.NOT_X.message().color("red"));
            return;
        }
        HeroData data = load(player);
        data.hero = hero;
        data.mode = 0;
        save(player, data);
        tell(player, chosenMessage(hero));
        runAs(player, Rules.giveCommand(hero.emblem()));
    }

    /** {@code /herox trust|fear <target> <amount>}. */
    public static void setValue(ServerPlayer target, boolean trust, int amount) {
        HeroData data = load(target);
        int v = Math.max(0, Math.min(Rules.MAX_VALUE, amount));
        if (trust) data.trust = v; else data.fear = v;
        save(target, data);
        status(target);
    }

    // --- events ----------------------------------------------------------------------------

    public static void onLogin(ServerPlayer player) {
        if (load(player).hero == null) help(player);
    }

    /** A living entity died; {@code killer} is the player credited, or null. */
    public static void onDeath(LivingEntity victim, ServerPlayer killer) {
        if (victim instanceof ServerPlayer) {
            ServerPlayer fallen = (ServerPlayer) victim;
            HeroData data = load(fallen);
            int loss = data.onDeath();
            save(fallen, data);
            tell(fallen, new Msg("msg.tobeherox.died", "You fell in front of everyone. Trust -%s.").arg(loss).color("red"));
        }
        if (killer == null || killer == victim) return;
        HeroData data = load(killer);
        HeroData.Standing was = data.standing();
        String kind = String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()));
        int[] outcome = data.onKill(kind);
        if (outcome[0] == 0 && outcome[1] == 0) return;
        save(killer, data);
        if (outcome[1] > 0) {
            tell(killer, new Msg("msg.tobeherox.feared", "The public saw that. Trust %s, Fear +%s.")
                    .arg(outcome[0]).arg(outcome[1]).color("dark_red"));
        }
        if (was != HeroData.Standing.VILLAIN && data.standing() == HeroData.Standing.VILLAIN) {
            MinecraftServer server = killer.getServer();
            if (server != null) {
                broadcast(server, new Msg("msg.tobeherox.became_villain", "The public now fears %s. A villain is born.")
                        .arg(killer.getGameProfile().getName()).color("dark_red"));
            }
        }
    }

    /** Call at the end of every server tick. */
    public static void onServerTick(MinecraftServer server) {
        ticks++;
        if (!setUp) {
            setUp = true;
            for (String line : Rules.setupCommands()) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            }
        }
        if (ticks % 20 == 0) everySecond(server, ticks / 20);
    }

    /** Resets the session when a server stops (single player can open another world). */
    public static void onServerStopped() {
        READY_AT.clear();
        ticks = 0;
        setUp = false;
        crowned = null;
    }

    private static void everySecond(MinecraftServer server, long seconds) {
        // X's timed powers (folded paper, open dimensions) run once a second as the server.
        for (String line : Rules.worldSecondCommands()) {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
        }
        List<Rules.Entry<ServerPlayer>> ranked = ranked(server);
        Rules.Entry<ServerPlayer> top = Rules.crowned(ranked);
        String now = top == null ? null : top.name;
        if (now != null && !now.equals(crowned)) {
            broadcast(server, new Msg("msg.tobeherox.crowned", "%s is the #1 hero: the new X!").arg(now).color("gold"));
        }
        crowned = now;
        for (int i = 0; i < ranked.size(); i++) {
            ServerPlayer player = ranked.get(i).value;
            HeroData data = load(player);
            boolean changed = false;
            if (seconds % Rules.PUBLIC_WATCH_SECONDS == 0 && data.standing() != HeroData.Standing.VILLAIN
                    && !player.serverLevel().getEntitiesOfClass(Villager.class,
                            player.getBoundingBox().inflate(24)).isEmpty()) {
                data.addTrust(Rules.PUBLIC_WATCH_TRUST);
                changed = true;
            }
            if (seconds % Rules.FEAR_DECAY_SECONDS == 0 && data.fear > 0) {
                data.addFear(-1);
                changed = true;
            }
            boolean xNow = ranked.get(i) == top;
            for (String line : Rules.secondCommands(data, i, player.getGameProfile().getName())) {
                if (xNow && line.contains("msg.tobeherox.lost_x")) continue;
                runAs(player, line);
            }
            if (data.hero == Hero.X && !xNow) {
                data.hero = Hero.NICE;
                changed = true;
            }
            if (changed) save(player, data);
        }
    }
}
