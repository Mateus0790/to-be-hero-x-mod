package dev.tobeherox.gametest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import dev.tobeherox.core.Hero;
import dev.tobeherox.core.HeroData;
import dev.tobeherox.mc.HeroService;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * In-game tests, run by each loader's game test server (`./gradlew runGameTestServer`): a mock
 * player uses every hero's power next to a zombie, and the test checks what really happened.
 *
 * <p>Shared by NeoForge 1.21.1 and Forge 1.20.1, so only APIs that are the same in both are used.
 * Every test has its own batch, so tests never see each other's players (the ranking and the
 * crown of X depend on who is online).
 */
public final class HeroGameTests {
    private HeroGameTests() {}

    private static final String NS = "tobeherox";
    private static final String ROOM = "empty"; // tobeherox:herogametests.empty
    // Ticks between placing the room and starting a test. Without them, on 1.20.1 a mob spawned in
    // a chunk that has only just loaded is sometimes not yet visible to @e selectors (seen as a
    // flaky "the zombie wasn't hurt" in CI, 1 run in 6), so the power's command missed it.
    private static final long SETUP = 20;

    // --- helpers ---------------------------------------------------------------------------

    /** A mock player standing in the room with the given saved state. */
    private static ServerPlayer player(GameTestHelper helper, int trust, int fear, Hero hero) {
        ServerPlayer player = MockPlayers.create(helper); // per loader: src/gametest of neoforge/ and forge/
        Vec3 at = helper.absoluteVec(new Vec3(8.5, 1, 4.5));
        player.moveTo(at.x, at.y, at.z, 0, 0); // facing +Z, towards the zombie
        HeroService.save(player, new HeroData(trust, fear, hero, 0));
        return player;
    }

    /** A zombie 3 blocks in front of the player, made unable to move so distances stay put. */
    private static Zombie zombie(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(8, 1, 7));
        zombie.setNoAi(true);
        return zombie;
    }

    /** Where things were, for failure messages. */
    private static String where(ServerPlayer player, Zombie zombie) {
        return String.format(" (player at %.1f %.1f %.1f, zombie at %.1f %.1f %.1f, distance %.2f, zombie health %.1f/%.1f, removed %s, invulnerable time %d, zombies seen nearby %d)",
                player.getX(), player.getY(), player.getZ(), zombie.getX(), zombie.getY(), zombie.getZ(),
                player.distanceTo(zombie), zombie.getHealth(), zombie.getMaxHealth(), zombie.isRemoved(), zombie.invulnerableTime,
                player.serverLevel().getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(6)).size());
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        MinecraftServer server = helper.getLevel().getServer();
        server.getPlayerList().remove(player);
    }

    private static void check(GameTestHelper helper, boolean ok, String what) {
        if (!ok) helper.fail(what);
    }

    private static void runAs(ServerPlayer player, String command) {
        HeroService.runAs(player, command);
    }

    // --- the commands the rules produce ----------------------------------------------------

    /** Every distinct command the rules can produce parses with this version's dispatcher. */
    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "commands")
    public static void everyCommandParses(GameTestHelper helper) {
        ServerPlayer player = player(helper, 100, 0, Hero.NICE);
        MinecraftServer server = helper.getLevel().getServer();
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        CommandSourceStack source = player.createCommandSourceStack().withSuppressedOutput().withPermission(2);
        List<String> bad = new ArrayList<>();
        for (String command : SmokeCommands.ALL) {
            ParseResults<CommandSourceStack> parsed = dispatcher.parse(command, source);
            if (parsed.getReader().canRead() || !parsed.getExceptions().isEmpty()) {
                String why = parsed.getExceptions().isEmpty()
                        ? "stops at column " + parsed.getReader().getCursor()
                        : parsed.getExceptions().values().iterator().next().getMessage();
                bad.add(command + "  <-  " + why);
            }
        }
        leave(helper, player);
        if (!bad.isEmpty()) {
            helper.fail(bad.size() + " of " + SmokeCommands.ALL.length + " commands don't parse:\n  "
                    + String.join("\n  ", bad));
        }
        helper.succeed();
    }

    /** The scoreboard objectives exist once the server has ticked. */
    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "setup")
    public static void objectivesAreSetUp(GameTestHelper helper) {
        helper.succeedWhen(() -> {
            for (String name : new String[] {"herox_trust", "herox_dmg", "herox_tmp"}) {
                check(helper, helper.getLevel().getScoreboard().getObjective(name) != null, "no objective " + name);
            }
        });
    }

    /** The Trust Meter recipe loaded (each version has its own recipe format). */
    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "recipe")
    public static void trustMeterRecipeLoads(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        check(helper, server.getRecipeManager().byKey(ResourceLocation.tryParse("tobeherox:trust_meter")).isPresent(),
                "the Trust Meter recipe didn't load");
        helper.succeed();
    }

    /** {@code /herox} works for a player, and choosing a hero hands out its emblem. */
    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "herox_command")
    public static void heroxCommandChoosesAndGivesEmblem(GameTestHelper helper) {
        ServerPlayer player = player(helper, 100, 0, null);
        for (String c : new String[] {"herox", "herox status", "herox ranking", "herox choose queen"}) runAs(player, c);
        check(helper, HeroService.load(player).hero == Hero.QUEEN, "/herox choose queen didn't make the player Queen");
        boolean hasEmblem = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && "tobeherox:queen_emblem".equals(
                    String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem())))) {
                hasEmblem = true;
            }
        }
        check(helper, hasEmblem, "/herox choose queen didn't give the Queen emblem");
        runAs(player, "herox choose x");
        check(helper, HeroService.load(player).hero == Hero.QUEEN, "a player who isn't X could choose X");
        leave(helper, player);
        helper.succeed();
    }

    // --- every hero's power ----------------------------------------------------------------

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "nice")
    public static void niceFlies(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.NICE);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.NICE);
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "Nice: the gauntlet punch didn't hurt the zombie" + where(player, zombie));
        check(helper, player.hasEffect(MobEffects.LEVITATION), "Nice: no levitation");
        check(helper, player.hasEffect(MobEffects.SLOW_FALLING), "Nice: no slow falling");
        check(helper, player.hasEffect(MobEffects.DAMAGE_BOOST), "Nice: no strength");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "lucky_cyan")
    public static void luckyCyanIsLucky(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.LUCKY_CYAN);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.LUCKY_CYAN);
        check(helper, player.hasEffect(MobEffects.LUCK), "Lucky Cyan: no luck");
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "Lucky Cyan: the lucky arrow missed the zombie" + where(player, zombie));
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "queen")
    public static void queenShieldsAndLiftsEnemies(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.QUEEN);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.QUEEN);
        check(helper, player.hasEffect(MobEffects.ABSORPTION), "Queen: no shield (absorption)");
        check(helper, player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Queen: no resistance");
        check(helper, zombie.hasEffect(MobEffects.LEVITATION), "Queen: the zombie isn't lifted" + where(player, zombie));
        check(helper, zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Queen: the zombie isn't stopped");
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "Queen: the spear didn't hit the zombie" + where(player, zombie));
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "ghostblade")
    public static void ghostbladeSlashes(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.GHOSTBLADE);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.GHOSTBLADE);
        check(helper, player.hasEffect(MobEffects.MOVEMENT_SPEED), "Ghostblade: no speed");
        check(helper, player.hasEffect(MobEffects.JUMP), "Ghostblade: no leap (jump boost)");
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "Ghostblade: the zombie wasn't hurt" + where(player, zombie));
        check(helper, !player.hasEffect(MobEffects.CONFUSION), "Ghostblade: nausea with no crowd");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "dragon_boy")
    public static void dragonBoyFeedsOnPain(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.DRAGON_BOY);
        Zombie zombie = zombie(helper);
        runAs(player, "scoreboard players set @s herox_dmg 120");
        HeroService.usePower(player, Hero.DRAGON_BOY);
        check(helper, player.hasEffect(MobEffects.DAMAGE_BOOST), "Dragon Boy: pain didn't give strength");
        check(helper, player.hasEffect(MobEffects.FIRE_RESISTANCE), "Dragon Boy: no fire resistance");
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "Dragon Boy: the breath didn't hurt the zombie" + where(player, zombie));
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "dragon_boy_no_pain")
    public static void dragonBoyWithoutPainIsWeak(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.DRAGON_BOY);
        runAs(player, "scoreboard players set @s herox_dmg 0");
        HeroService.usePower(player, Hero.DRAGON_BOY);
        check(helper, !player.hasEffect(MobEffects.DAMAGE_BOOST), "Dragon Boy: strength without pain");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "loli")
    public static void loliSuitsUp(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.LOLI);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.LOLI);
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "Loli: the rocket bat and missiles didn't hurt the zombie" + where(player, zombie));
        check(helper, player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Loli: no armor (resistance)");
        check(helper, player.hasEffect(MobEffects.DIG_SPEED), "Loli: no servo-strength (haste)");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "loli_no_trust")
    public static void loliNeedsNoTrust(GameTestHelper helper) {
        ServerPlayer player = player(helper, 0, 0, Hero.LOLI);
        HeroService.usePower(player, Hero.LOLI);
        check(helper, player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Loli: the suit failed at zero trust");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "johnny")
    public static void littleJohnnyCallsWolves(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.JOHNNY);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.JOHNNY);
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "Little Johnny: the boomerang didn't hit the zombie" + where(player, zombie));
        List<Wolf> wolves = helper.getLevel().getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(4));
        int ours = 0;
        for (Wolf wolf : wolves) {
            if (player.getUUID().equals(wolf.getOwnerUUID())) ours++;
        }
        check(helper, ours == 2, "Little Johnny: expected 2 wolves of his, found " + ours + " (of " + wolves.size() + ")");
        check(helper, HeroService.load(player).mode == 1, "Johnny: didn't switch to Big Johnny");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "ahu")
    public static void ahuChangesPersona(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.AHU);
        HeroService.usePower(player, Hero.AHU);
        check(helper, player.hasEffect(MobEffects.MOVEMENT_SPEED), "Ahu: the swift persona has no speed");
        check(helper, HeroService.load(player).mode == 1, "Ahu: didn't move to the next persona");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "ahu_karate")
    public static void ahuKaratePersonaChopsEnemies(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.AHU);
        HeroService.save(player, new HeroData(500, 0, Hero.AHU, 1));
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.AHU);
        check(helper, player.hasEffect(MobEffects.DAMAGE_BOOST), "Ahu: the karate persona has no strength");
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "Ahu: the karate chop didn't hurt the zombie" + where(player, zombie));
        check(helper, HeroService.load(player).mode == 2, "Ahu: didn't move to the fire-breather persona");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "ahu_fire")
    public static void ahuFireBreatherBurnsEnemies(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.AHU);
        HeroService.save(player, new HeroData(500, 0, Hero.AHU, 2));
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.AHU);
        check(helper, player.hasEffect(MobEffects.FIRE_RESISTANCE), "Ahu: the fire-breather isn't fire resistant");
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "Ahu: the flames didn't hurt the zombie" + where(player, zombie));
        check(helper, HeroService.load(player).mode == 0, "Ahu: didn't go back to the acrobat persona");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x")
    public static void xImaginesVictory(GameTestHelper helper) {
        ServerPlayer player = player(helper, 5000, 0, Hero.X);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.X);
        check(helper, player.hasEffect(MobEffects.REGENERATION), "X: no regeneration");
        // The snap flattens ("shadow") the nearest hostiles before the teleport: the zombie is gone.
        check(helper, zombie.getHealth() <= 0 || zombie.isRemoved(), "X: the snap didn't flatten the zombie" + where(player, zombie));
        leave(helper, player);
        helper.succeed();
    }

    // --- refusals --------------------------------------------------------------------------

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "no_trust")
    public static void noTrustNoPower(GameTestHelper helper) {
        ServerPlayer player = player(helper, 0, 0, Hero.NICE);
        HeroService.usePower(player, Hero.NICE);
        check(helper, !player.hasEffect(MobEffects.LEVITATION), "Nice flew with zero trust");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "not_x")
    public static void onlyTheCrownedXUsesX(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.X); // #1, but under 1000 trust: not crowned
        HeroService.usePower(player, Hero.X);
        check(helper, !player.hasEffect(MobEffects.REGENERATION), "an uncrowned player used X's power");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "wrong_emblem")
    public static void anotherHerosEmblemDoesNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.LOLI);
        HeroService.usePower(player, Hero.NICE);
        check(helper, !player.hasEffect(MobEffects.LEVITATION), "Loli used Nice's emblem");
        check(helper, HeroService.load(player).hero == Hero.LOLI, "using another emblem changed the hero");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "cooldown")
    public static void powersHaveCooldowns(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.AHU);
        HeroService.usePower(player, Hero.AHU);
        HeroService.usePower(player, Hero.AHU);
        check(helper, HeroService.load(player).mode == 1, "the second use ignored the cooldown");
        leave(helper, player);
        helper.succeed();
    }

    // --- trust, fear, death ----------------------------------------------------------------

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "kills")
    public static void killsMoveTrustAndFear(GameTestHelper helper) {
        ServerPlayer player = player(helper, 100, 0, Hero.NICE);
        HeroService.onDeath(zombie(helper), player);
        HeroData data = HeroService.load(player);
        check(helper, data.trust == 105 && data.fear == 0, "zombie kill: expected trust 105 fear 0, got " + data.trust + "/" + data.fear);
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        HeroService.onDeath(villager, player);
        data = HeroService.load(player);
        check(helper, data.trust == 55 && data.fear == 25, "villager kill: expected trust 55 fear 25, got " + data.trust + "/" + data.fear);
        HeroService.onDeath(villager, player);
        data = HeroService.load(player);
        check(helper, data.standing() == HeroData.Standing.VILLAIN, "two villager kills didn't make a villain");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "death")
    public static void dyingCostsTrust(GameTestHelper helper) {
        ServerPlayer player = player(helper, 300, 0, Hero.NICE);
        HeroService.onDeath(player, null);
        int trust = HeroService.load(player).trust;
        check(helper, trust == 270, "death at 300 trust: expected 270, got " + trust);
        leave(helper, player);
        helper.succeed();
    }

    // --- the once-a-second systems -----------------------------------------------------------
    // They run every 30 s (public watch) and 60 s (fear decay) of server time, so these tests wait.

    /** Being seen by villagers earns Trust. */
    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "public_watch", timeoutTicks = 800)
    public static void villagersWatchingEarnTrust(GameTestHelper helper) {
        ServerPlayer player = player(helper, 100, 0, Hero.NICE);
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        villager.setNoAi(true);
        helper.succeedWhen(() -> {
            int trust = HeroService.load(player).trust;
            check(helper, trust >= 102, "no Trust from being watched yet (" + trust + ")");
            leave(helper, player);
        });
    }

    /** Fear fades with time. */
    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "fear_decay", timeoutTicks = 1400)
    public static void fearFades(GameTestHelper helper) {
        ServerPlayer player = player(helper, 100, 10, Hero.NICE);
        helper.succeedWhen(() -> {
            int fear = HeroService.load(player).fear;
            check(helper, fear < 10, "Fear hasn't faded yet (" + fear + ")");
            leave(helper, player);
        });
    }

    /** A player holding X's title without being #1 with 1000 Trust goes back to Nice. */
    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "dethroned", timeoutTicks = 100)
    public static void aDethronedXBecomesNice(GameTestHelper helper) {
        ServerPlayer player = player(helper, 500, 0, Hero.X);
        helper.succeedWhen(() -> {
            check(helper, HeroService.load(player).hero == Hero.NICE, "still X without the crown");
            leave(helper, player);
        });
    }

    /** A villain's power spreads Darkness to the people around. */
    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "villain")
    public static void villainsSpreadFear(GameTestHelper helper) {
        ServerPlayer villain = player(helper, 40, 60, Hero.NICE); // Fear >= 50 and above Trust
        ServerPlayer bystander = player(helper, 100, 0, Hero.NICE);
        Vec3 near = helper.absoluteVec(new Vec3(12.5, 1, 4.5)); // 4 blocks away
        bystander.moveTo(near.x, near.y, near.z, 0, 0);
        HeroService.usePower(villain, Hero.NICE);
        check(helper, bystander.hasEffect(MobEffects.DARKNESS), "the bystander isn't afraid (no darkness)");
        check(helper, !villain.hasEffect(MobEffects.DARKNESS), "the villain frightened himself");
        leave(helper, villain);
        leave(helper, bystander);
        helper.succeed();
    }
}
