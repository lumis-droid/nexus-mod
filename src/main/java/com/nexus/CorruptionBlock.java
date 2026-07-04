package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Bloc "Corruption" : une fois posé, il contamine les blocs alentour (→ blocs vanilla aléatoires) en se propageant. */
public class CorruptionBlock extends BaseEntityBlock {
    public CorruptionBlock(Properties p) { super(p); }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CorruptionBlockEntity(pos, state); }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof net.minecraft.server.level.ServerLevel sl) {
            NexusSavedData d = NexusSavedData.get(sl);
            if (d.corruptionSources.remove(pos.asLong())) d.setDirty();
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == NexusMod.CORRUPTION_BE.get()
                ? (lvl, p, st, be) -> CorruptionBlockEntity.serverTick(lvl, p, st, (CorruptionBlockEntity) be)
                : null;
    }
}
