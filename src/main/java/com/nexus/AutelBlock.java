package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;

public class AutelBlock extends Block {
    public AutelBlock(Properties p) { super(p); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).is(NexusMod.ASTREON.get()))
            return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level instanceof ServerLevel sl) {
            boolean ok = NexusRitual.trigger(sl, pos, player);
            if (!ok)
                player.displayClientMessage(Component.translatable("message.nexus.ritual_cooldown").withStyle(ChatFormatting.RED), true);
        }
        return InteractionResult.CONSUME;
    }
}
