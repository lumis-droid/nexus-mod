package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class LootboxItem extends Item {
    public LootboxItem(Properties p) { super(p); }

    @Override public boolean isFoil(ItemStack s) { return true; }

    public static String typeOf(ItemStack s) {
        return s.getTag() != null ? s.getTag().getString("type") : "";
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(level instanceof ServerLevel sl))
            return InteractionResultHolder.success(stack);
        String type = typeOf(stack);
        NexusLootData data = NexusLootData.get(sl.getServer());
        LootboxType lt = data.types.get(type);
        if (lt == null || lt.items.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.nexus.lootbox_empty").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        for (ItemStack loot : lt.roll(sl.random)) {
            if (!player.getInventory().add(loot)) player.drop(loot, false);
        }
        stack.shrink(1);
        sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.4f);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                player.getX(), player.getY() + 1, player.getZ(), 25, 0.4, 0.6, 0.4, 0.1);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        String type = typeOf(stack);
        if (type.isEmpty()) return Component.translatable(getDescriptionId()).copy().withStyle(ChatFormatting.LIGHT_PURPLE);
        return Component.translatable("item.nexus.lootbox.named", type).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.nexus.lootbox").withStyle(ChatFormatting.GRAY));
    }
}
