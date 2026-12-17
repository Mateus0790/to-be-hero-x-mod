package dev.tobeherox.forge;

import dev.tobeherox.core.Hero;
import dev.tobeherox.mc.EmblemItem;
import dev.tobeherox.mc.HeroCommands;
import dev.tobeherox.mc.HeroService;
import dev.tobeherox.mc.TrustMeterItem;
import net.minecraftforge.event.RegisterGameTestsEvent;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.server.ServerLifecycleHooks;

/** To Be Hero X for Forge 1.20.1. The game logic is shared in {@code mc-common/}. */
@Mod(ToBeHeroX.MOD_ID)
public final class ToBeHeroX {
    public static final String MOD_ID = "tobeherox";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    private static final Map<Hero, RegistryObject<Item>> EMBLEMS = new EnumMap<>(Hero.class);

    static {
        for (Hero hero : Hero.values()) {
            EMBLEMS.put(hero, ITEMS.register(hero.id() + "_emblem",
                    () -> new EmblemItem(hero, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))));
        }
    }

    private static final RegistryObject<Item> TRUST_METER = ITEMS.register("trust_meter",
            () -> new TrustMeterItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    private static final RegistryObject<CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tobeherox"))
                    .icon(() -> new ItemStack(EMBLEMS.get(Hero.X).get()))
                    .displayItems((params, output) -> {
                        output.accept(TRUST_METER.get());
                        for (Hero hero : Hero.values()) output.accept(EMBLEMS.get(hero).get());
                    })
                    .build());

    public ToBeHeroX() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        TABS.register(modBus);
        // The in-game tests live in the gametest source set, which only the test runs load.
        modBus.addListener((RegisterGameTestsEvent e) -> {
            try {
                e.register(Class.forName("dev.tobeherox.gametest.HeroGameTests"));
            } catch (ClassNotFoundException notATestRun) {
                // A normal game: no tests to register.
            }
        });
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> HeroCommands.register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END) return;
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) HeroService.onServerTick(server);
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> HeroService.onServerStopped());
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer player) HeroService.onLogin(player);
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> {
            if (e.getOriginal() instanceof ServerPlayer original && e.getEntity() instanceof ServerPlayer respawned) {
                HeroService.copyOnRespawn(original, respawned);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            if (e.getEntity().level().isClientSide()) return;
            ServerPlayer killer = e.getSource().getEntity() instanceof ServerPlayer p ? p : null;
            HeroService.onDeath(e.getEntity(), killer);
        });
    }
}
