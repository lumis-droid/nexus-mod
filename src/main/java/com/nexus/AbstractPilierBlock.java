package com.nexus;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.Containers;

public abstract class AbstractPilierBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 16, 13);

    protected AbstractPilierBlock(Properties p) { super(p); }

    public abstract boolean accepts(ItemStack s);

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PilierBlockEntity be)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack inHand = player.getItemInHand(hand);
        if (be.getHeld().isEmpty()) {
            if (inHand.isEmpty() || !accepts(inHand)) return InteractionResult.CONSUME;
            ItemStack one = inHand.copy(); one.setCount(1);
            be.setHeld(one);
            if (!player.getAbilities().instabuild) inHand.shrink(1);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.4f);
            return InteractionResult.CONSUME;
        } else {
            ItemStack out = be.getHeld();
            be.setHeld(ItemStack.EMPTY);
            if (!player.getInventory().add(out)) player.drop(out, false);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7f, 1.0f);
            return InteractionResult.CONSUME;
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PilierBlockEntity be) {
            if (!be.getHeld().isEmpty())
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, be.getHeld());
            if ((!be.glass.isEmpty() || !be.arena.isEmpty()) && level instanceof net.minecraft.server.level.ServerLevel sl)
                TotemLogic.removeStructures(sl, be);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PilierBlockEntity(pos, state); }
}
