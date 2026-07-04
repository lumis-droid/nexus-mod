package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Caisse à Microp posée : couvercle qui se retire au clic, montre le Microp, re-clic le relâche. */
public class CaisseBlock extends BaseEntityBlock {
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty OPEN =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 8, 12);

    public CaisseBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(OPEN, false)); }

    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) { b.add(OPEN); }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CaisseBlockEntity(pos, state); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        boolean open = state.getValue(OPEN);
        CaisseBlockEntity be = level.getBlockEntity(pos) instanceof CaisseBlockEntity b ? b : null;
        ServerPlayer sp = player instanceof ServerPlayer s ? s : null;

        if (!open) {
            level.setBlock(pos, state.setValue(OPEN, true), 3);
            level.playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.7f, 1.4f);
            return InteractionResult.CONSUME;
        }
        if (be != null && !be.isEmpty()) {
            ServerLevel sl = (ServerLevel) level;
            MicropSnapshot.spawn(sl, be.getSnap(), pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5);
            be.clear();
            sl.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.7f, 1.4f);
            if (sp != null) sp.displayClientMessage(Component.literal("§a✦ Microp relâché.").withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.CONSUME;
        }
        level.setBlock(pos, state.setValue(OPEN, false), 3);
        level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.7f, 1.2f);
        return InteractionResult.CONSUME;
    }

    @Override
    public void playerWillDestroy(Level l, BlockPos pos, BlockState st, Player pl) {
        if (!l.isClientSide && !pl.isCreative() && l.getBlockEntity(pos) instanceof CaisseBlockEntity be) {
            ItemStack s = be.isEmpty() ? new ItemStack(NexusMod.CAISSE_ITEM.get()) : CaisseItem.filled(be.getSnap());
            popResource(l, pos, s);
        }
        super.playerWillDestroy(l, pos, st, pl);
    }

    @Override public ItemStack getCloneItemStack(BlockGetter l, BlockPos pos, BlockState st) {
        if (l.getBlockEntity(pos) instanceof CaisseBlockEntity be && !be.isEmpty()) return CaisseItem.filled(be.getSnap());
        return new ItemStack(NexusMod.CAISSE_ITEM.get());
    }
}
