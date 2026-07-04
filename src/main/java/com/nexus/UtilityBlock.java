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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Bloc utilitaire d'élevage (4 variantes selon Kind). Un seul BlockEntity partagé. */
public class UtilityBlock extends BaseEntityBlock {
    public enum Kind { DISTRIBUTEUR, LAMPE, INCUBATEUR, FERTILITE }
    public final Kind kind;

    public UtilityBlock(Kind kind, Properties p) { super(p); this.kind = kind; }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new UtilityBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
        return l.isClientSide ? null : createTickerHelper(type, NexusMod.UTILITY_BE.get(), UtilityBlockEntity::serverTick);
    }

    /** MIGRATION : le vieux bloc devient la nouvelle entité posable (les Crocs du distributeur sont transférés). */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        UtilityEntity e = NexusMod.UTILITY_ENTITE.get().create(level);
        if (e != null) {
            e.setKind(switch (kind) { case LAMPE -> UtilityEntity.LAMPE; case INCUBATEUR -> UtilityEntity.INCUBATEUR; case FERTILITE -> UtilityEntity.FERTILITE; default -> UtilityEntity.DISTRIBUTEUR; });
            if (level.getBlockEntity(pos) instanceof UtilityBlockEntity be) e.setCrocs(be.getCrocs());
            e.moveTo(pos.getX() + 0.5, pos.getY() + 0.02, pos.getZ() + 0.5, 0, 0);
            level.removeBlockEntity(pos);
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            level.addFreshEntity(e);
            level.playSound(null, pos, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.7f, 1.3f);
            if (player instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.literal("§d✦ Utilitaire modernisé ! §7(posable dans l'enclos, sneak+pince pour déplacer)").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return InteractionResult.CONSUME;
    }
}
