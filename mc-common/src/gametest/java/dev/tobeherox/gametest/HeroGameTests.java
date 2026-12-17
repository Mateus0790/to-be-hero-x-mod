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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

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
            for (String name : new String[] {"herox_trust", "herox_dmg", "herox_tmp", "herox_timer"}) {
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

    // --- X: every ability --------------------------------------------------------------------

    private static final String PAPER = "tobeherox:paper_world";
    private static final String TESSERACT = "tobeherox:tesseract";

    /** The crowned X with ability {@code mode} selected. */
    private static ServerPlayer xPlayer(GameTestHelper helper, int mode) {
        // A failed test leaves its mock player online, and two X candidates share the crown:
        // start every X test alone.
        MinecraftServer server = helper.getLevel().getServer();
        for (ServerPlayer old : new ArrayList<>(server.getPlayerList().getPlayers())) server.getPlayerList().remove(old);
        ServerPlayer player = player(helper, 5000, 0, Hero.X);
        HeroService.save(player, new HeroData(5000, 0, Hero.X, mode));
        return player;
    }

    private static ServerLevel level(GameTestHelper helper, String id) {
        return helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.tryParse(id)));
    }

    private static boolean in(Entity entity, String id) {
        return entity.level().dimension().location().toString().equals(id);
    }

    private static void server(GameTestHelper helper, String command) {
        MinecraftServer server = helper.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    /** Ends the open dimension at the next once-a-second update. */
    private static void closeDimension(GameTestHelper helper) {
        server(helper, "scoreboard players set @e[type=minecraft:marker,tag=herox_home] herox_timer 1");
    }

    /**
     * The game-test server creates only the overworld, the Nether and the End (data pack dimensions
     * are ignored there), so the tests that open one of X's dimensions pass with a note on it and
     * really run on a dedicated server (`/test runall`, see docs/DESIGN.md).
     */
    private static boolean noDimension(GameTestHelper helper, String id) {
        if (level(helper, id) != null) return false;
        System.out.println("[tobeherox] SKIPPED on the game-test server (no data pack dimensions): needs " + id);
        helper.succeed();
        return true;
    }

    private static <T extends Entity> List<T> near(ServerLevel level, Class<T> type, double x, double y, double z, double r) {
        return level.getEntitiesOfClass(type, new AABB(x - r, y - r, z - r, x + r, y + r, z + r));
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_select")
    public static void xSneakSelectsTheNextAbilityWithoutCooldown(GameTestHelper helper) {
        ServerPlayer player = xPlayer(helper, 0);
        Zombie zombie = zombie(helper);
        player.setShiftKeyDown(true);
        HeroService.usePower(player, Hero.X);
        HeroService.usePower(player, Hero.X);
        check(helper, HeroService.load(player).mode == 2, "X: sneak + use didn't select (mode " + HeroService.load(player).mode + ")");
        check(helper, zombie.getHealth() == zombie.getMaxHealth(), "X: selecting an ability used it");
        player.setShiftKeyDown(false);
        HeroService.usePower(player, Hero.X);
        check(helper, zombie.isRemoved() || zombie.getHealth() < zombie.getMaxHealth(), "X: the selected coin trickshot didn't run");
        check(helper, HeroService.load(player).mode == 2, "X: using an ability changed the selection");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x")
    public static void xShadowFlattensTheEnemy(GameTestHelper helper) {
        ServerPlayer player = xPlayer(helper, 0);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.X);
        check(helper, zombie.getHealth() <= 0 || zombie.isRemoved(), "X shadow: the zombie wasn't flattened" + where(player, zombie));
        check(helper, !player.hasEffect(MobEffects.CONFUSION), "X: dizzy");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_paper", timeoutTicks = 260)
    public static void xPaperFoldsTheEnemyThenGivesItBack(GameTestHelper helper) {
        ServerPlayer player = xPlayer(helper, 1);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.X);
        check(helper, zombie.getTags().contains("herox_folded"), "X paper: the zombie wasn't folded");
        check(helper, zombie.hasEffect(MobEffects.INVISIBILITY), "X paper: the zombie isn't hidden behind the paper");
        check(helper, !near(helper.getLevel(), Display.BlockDisplay.class, zombie.getX(), zombie.getY(), zombie.getZ(), 2).isEmpty(),
                "X paper: no paper cut-out");
        helper.runAfterDelay(180, () -> {
            check(helper, !zombie.getTags().contains("herox_folded"), "X paper: the zombie stayed folded");
            check(helper, !zombie.isNoAi(), "X paper: the zombie wasn't given back");
            check(helper, near(helper.getLevel(), Display.BlockDisplay.class, zombie.getX(), zombie.getY(), zombie.getZ(), 2).isEmpty(),
                    "X paper: the cut-out stayed");
            leave(helper, player);
            helper.succeed();
        });
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_coin")
    public static void xCoinTrickshotHits(GameTestHelper helper) {
        ServerPlayer player = xPlayer(helper, 2);
        Zombie zombie = zombie(helper);
        HeroService.usePower(player, Hero.X);
        check(helper, zombie.isRemoved() || zombie.getHealth() < zombie.getMaxHealth(), "X coin: missed" + where(player, zombie));
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_energy")
    public static void xEnergyConversionEatsShots(GameTestHelper helper) {
        ServerPlayer player = xPlayer(helper, 3);
        Arrow arrow = helper.spawn(EntityType.ARROW, new BlockPos(8, 2, 6));
        HeroService.usePower(player, Hero.X);
        check(helper, arrow.isRemoved(), "X energy: the arrow is still there");
        check(helper, player.hasEffect(MobEffects.ABSORPTION), "X energy: no energy shield");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_matter")
    public static void xMatterTurnsAVehicleIntoASword(GameTestHelper helper) {
        ServerPlayer player = xPlayer(helper, 4);
        Minecart cart = helper.spawn(EntityType.MINECART, new BlockPos(8, 1, 6));
        HeroService.usePower(player, Hero.X);
        check(helper, cart.isRemoved(), "X matter: the minecart is still there");
        check(helper, player.getInventory().contains(new ItemStack(Items.IRON_SWORD)), "X matter: no sword");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_image")
    public static void xImageManifestsASteed(GameTestHelper helper) {
        ServerPlayer player = xPlayer(helper, 5);
        helper.spawn(EntityType.GLOW_ITEM_FRAME, new BlockPos(8, 2, 8));
        HeroService.usePower(player, Hero.X);
        List<Horse> horses = near(helper.getLevel(), Horse.class, player.getX(), player.getY(), player.getZ(), 3);
        check(helper, horses.size() == 1 && horses.get(0).isTamed(), "X image: no tamed Thundersteed (" + horses.size() + ")");
        check(helper, player.getInventory().contains(new ItemStack(Items.SADDLE)), "X image: no saddle");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_teleport")
    public static void xTeleportTakesHisFriendsAlong(GameTestHelper helper) {
        ServerPlayer player = xPlayer(helper, 6);
        ServerPlayer friend = player(helper, 100, 0, Hero.NICE);
        friend.moveTo(player.getX() + 2, player.getY(), player.getZ(), 0, 0);
        Zombie zombie = zombie(helper);
        double z0 = player.getZ();
        double zombieY = zombie.getY();
        HeroService.usePower(player, Hero.X);
        check(helper, player.getZ() - z0 > 12, "X teleport: X didn't move (" + (player.getZ() - z0) + ")");
        check(helper, friend.distanceTo(player) < 4, "X teleport: the friend was left behind (" + friend.distanceTo(player) + ")");
        check(helper, zombie.getY() - zombieY > 10, "X teleport: the zombie wasn't thrown into the air");
        leave(helper, friend);
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_form2d")
    public static void xBecomesAPicture(GameTestHelper helper) {
        ServerPlayer player = xPlayer(helper, 7);
        HeroService.usePower(player, Hero.X);
        check(helper, player.hasEffect(MobEffects.INVISIBILITY), "X 2D form: visible");
        check(helper, player.getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier() == 4, "X 2D form: can be hurt");
        leave(helper, player);
        helper.succeed();
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_prison", timeoutTicks = 200)
    public static void xPrisonTrapsTheEnemyInThe2dWorld(GameTestHelper helper) {
        if (noDimension(helper, PAPER)) return;
        ServerPlayer player = xPlayer(helper, 8);
        Zombie zombie = zombie(helper);
        double zx = zombie.getX();
        double zz = zombie.getZ();
        HeroService.usePower(player, Hero.X);
        helper.runAfterDelay(60, () -> {
            check(helper, zombie.isRemoved(), "X prison: the zombie is still in the 3D world" + where(player, zombie));
            ServerLevel paper = level(helper, PAPER);
            check(helper, paper != null, "X prison: the 2D world dimension didn't load");
            check(helper, !near(paper, Zombie.class, zx, -62, zz, 3).isEmpty(), "X prison: no zombie in the 2D world");
            closeDimension(helper);
        });
        helper.runAfterDelay(110, () -> {
            check(helper, near(level(helper, PAPER), Zombie.class, zx, -62, zz, 3).isEmpty(), "X prison: the zombie is still trapped");
            check(helper, !near(helper.getLevel(), Zombie.class, player.getX(), player.getY(), player.getZ(), 3).isEmpty(),
                    "X prison: the zombie didn't come back");
            leave(helper, player);
            helper.succeed();
        });
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_battlespace", timeoutTicks = 200)
    public static void xBattlespaceIsAClosed2dArena(GameTestHelper helper) {
        if (noDimension(helper, PAPER)) return;
        ServerPlayer player = xPlayer(helper, 9);
        zombie(helper);
        double x = player.getX();
        double z = player.getZ();
        HeroService.usePower(player, Hero.X);
        check(helper, in(player, PAPER), "X battlespace: X isn't in the 2D world (" + player.level().dimension().location()
                + "; levels " + helper.getLevel().getServer().levelKeys() + ")");
        helper.runAfterDelay(60, () -> {
            ServerLevel paper = level(helper, PAPER);
            check(helper, paper.getBlockState(BlockPos.containing(x + 13, -61, z)).is(Blocks.WHITE_CONCRETE), "X battlespace: no arena wall");
            check(helper, !near(paper, Zombie.class, x, -62, z, 6).isEmpty(), "X battlespace: the zombie isn't in the arena");
            closeDimension(helper);
        });
        helper.runAfterDelay(110, () -> {
            check(helper, !in(player, PAPER), "X battlespace: X didn't come back");
            check(helper, level(helper, PAPER).getBlockState(BlockPos.containing(x + 13, -61, z)).isAir(), "X battlespace: the arena wasn't cleared");
            leave(helper, player);
            helper.succeed();
        });
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_world2d", timeoutTicks = 260)
    public static void xGoesInto2dAndBackTo3d(GameTestHelper helper) {
        if (noDimension(helper, PAPER)) return;
        ServerPlayer player = xPlayer(helper, 10);
        String home = player.level().dimension().location().toString();
        HeroService.usePower(player, Hero.X);
        check(helper, in(player, PAPER), "X 2D world: X didn't go 2D");
        helper.runAfterDelay(120, () -> {
            HeroService.usePower(player, Hero.X); // the 5 s cooldown is over
            check(helper, in(player, home), "X 2D world: X didn't come back to 3D (" + player.level().dimension().location() + ")");
            check(helper, !player.getTags().contains("herox_in2d"), "X 2D world: still tagged as 2D");
            leave(helper, player);
            helper.succeed();
        });
    }

    @GameTest(templateNamespace = NS, template = ROOM, setupTicks = SETUP, batch = "x_tesseract", timeoutTicks = 220)
    public static void xOpensThe4thDimensionAndTimeMovesOn(GameTestHelper helper) {
        if (noDimension(helper, TESSERACT)) return;
        ServerPlayer player = xPlayer(helper, 11);
        Zombie zombie = zombie(helper);
        long time = helper.getLevel().getDayTime();
        HeroService.usePower(player, Hero.X);
        check(helper, zombie.hasEffect(MobEffects.GLOWING), "X 4D: omniscience didn't reveal the zombie");
        helper.runAfterDelay(65, () -> {
            check(helper, in(player, TESSERACT), "X 4D: X isn't in the tesseract (" + player.level().dimension().location() + ")");
            check(helper, player.level().getBlockState(BlockPos.containing(player.getX(), 99, player.getZ())).is(Blocks.GLASS), "X 4D: no glass floor");
            closeDimension(helper);
        });
        helper.runAfterDelay(115, () -> {
            check(helper, !in(player, TESSERACT), "X 4D: X didn't come back");
            check(helper, helper.getLevel().getDayTime() - time >= 6000, "X 4D: no time passed outside");
            leave(helper, player);
            helper.succeed();
        });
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
