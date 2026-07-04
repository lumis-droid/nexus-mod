package com.nexus;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class CiseauxItem extends Item {
    public CiseauxItem(Properties p) { super(p); }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.nexus.ciseaux").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        var server = player.getServer();
        if (server == null) return InteractionResult.PASS;
        if (NexusBondData.get(server).removeFor(target.getUUID())) {
            cut(player, stack, hand);
            NexusNetwork.syncBondsAll(server);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            var server = player.getServer();
            if (server != null && NexusBondData.get(server).removeFor(player.getUUID())) {
                cut(player, player.getItemInHand(hand), hand);
                NexusNetwork.syncBondsAll(server);
            }
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    private void cut(Player player, ItemStack stack, InteractionHand hand) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1f, 1.1f);
        player.displayClientMessage(Component.translatable("message.nexus.corde_cut").withStyle(ChatFormatting.GREEN), true);
        if (!player.getAbilities().instabuild) stack.hurtAndBreak(1, player, pl -> pl.broadcastBreakEvent(hand));
    }
}
