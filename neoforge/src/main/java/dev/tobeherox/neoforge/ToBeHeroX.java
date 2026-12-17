package dev.tobeherox.neoforge;

import dev.tobeherox.core.Hero;
import dev.tobeherox.mc.EmblemItem;
import dev.tobeherox.mc.HeroCommands;
import dev.tobeherox.mc.HeroService;
import dev.tobeherox.mc.TrustMeterItem;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** To Be Hero X for NeoForge 1.21.1. The game logic is shared in {@code mc-common/}. */
@Mod(ToBeHeroX.MOD_ID)
public final class ToBeHeroX {
    public static final String MOD_ID = "tobeherox";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    private static final Map<Hero, DeferredItem<Item>> EMBLEMS = new EnumMap<>(Hero.class);

    static {
        for (Hero hero : Hero.values()) {
            EMBLEMS.put(hero, ITEMS.register(hero.id() + "_emblem",
                    () -> new EmblemItem(hero, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))));
        }
    }

    private static final DeferredItem<Item> TRUST_METER = ITEMS.register("trust_meter",
            () -> new TrustMeterItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    private static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tobeherox"))
                    .icon(() -> new ItemStack(EMBLEMS.get(Hero.X).get()))
                    .displayItems((params, output) -> {
                        output.accept(TRUST_METER.get());
                        for (Hero hero : Hero.values()) output.accept(EMBLEMS.get(hero).get());
                    })
                    .build());

    public ToBeHeroX(IEventBus modBus) {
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
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> HeroCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> HeroService.onServerTick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> HeroService.onServerStopped());
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer player) HeroService.onLogin(player);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> {
            if (e.getOriginal() instanceof ServerPlayer original && e.getEntity() instanceof ServerPlayer respawned) {
                HeroService.copyOnRespawn(original, respawned);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            if (e.getEntity().level().isClientSide()) return;
            ServerPlayer killer = e.getSource().getEntity() instanceof ServerPlayer p ? p : null;
            HeroService.onDeath(e.getEntity(), killer);
        });
    }
}
