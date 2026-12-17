package dev.tobeherox.mc;

import dev.tobeherox.core.Hero;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A hero's emblem: right-click uses the hero's power. */
public class EmblemItem extends Item {
    private final Hero hero;

    public EmblemItem(Hero hero, Properties properties) {
        super(properties);
        this.hero = hero;
    }

    public Hero hero() {
        return hero;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer) HeroService.usePower((ServerPlayer) player, hero);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
