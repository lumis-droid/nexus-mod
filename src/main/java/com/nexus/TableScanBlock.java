package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Table de scan : pose une Caisse pleine dessus pour lire les stats du Microp (niveau, bonheur). */
public class TableScanBlock extends BaseEntityBlock {
    public TableScanBlock(Properties p) { super(p); }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TableScanBlockEntity(pos, state); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof TableScanBlockEntity be && be.hasCaisse()) popResource(level, pos, be.getCaisse());
        level.removeBlock(pos, false);
        popResource(level, pos, new ItemStack(NexusMod.STATION_SCAN_ITEM.get()));
        level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6f, 1.4f);
        sp.displayClientMessage(Component.literal("§6La Table de scan est remplacée par la §fStation de scan§6 : pose-la dans l'enclos à la pince, puis clique un Microp posé dessus.").withStyle(ChatFormatting.GOLD), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void playerWillDestroy(Level l, BlockPos pos, BlockState st, Player pl) {
        if (!l.isClientSide && l.getBlockEntity(pos) instanceof TableScanBlockEntity be && be.hasCaisse()) popResource(l, pos, be.getCaisse());
        super.playerWillDestroy(l, pos, st, pl);
    }
}
