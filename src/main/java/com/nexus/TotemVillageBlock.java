package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Totem du Village : bloc de 2 de haut. Crée une zone protégée contre la corruption, améliorable au clic droit. */
public class TotemVillageBlock extends BaseEntityBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public TotemVillageBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HALF); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        Level l = ctx.getLevel();
        if (pos.getY() < l.getMaxBuildHeight() - 1 && l.getBlockState(pos.above()).canBeReplaced(ctx))
            return defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER);
        return null;
    }

    @Override
    public void setPlacedBy(Level l, BlockPos pos, BlockState st, net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        l.setBlock(pos.above(), defaultBlockState().setValue(HALF, DoubleBlockHalf.UPPER), 3);
        if (l instanceof ServerLevel sl && placer instanceof ServerPlayer sp) {
            NexusSavedData d = NexusSavedData.get(sl);
            if (d.totemPos != Long.MIN_VALUE && d.totemPos != pos.asLong())
                sp.displayClientMessage(net.minecraft.network.chat.Component.literal("§eUn Totem du Village est déjà actif ailleurs — celui-ci restera inerte.").withStyle(net.minecraft.ChatFormatting.YELLOW), false);
            else
                sp.displayClientMessage(net.minecraft.network.chat.Component.literal("§a✦ Village fondé ! Clic droit pour l'améliorer.").withStyle(net.minecraft.ChatFormatting.GREEN), false);
        }
    }

    @Override
    public boolean canSurvive(BlockState st, LevelReader l, BlockPos pos) {
        if (st.getValue(HALF) == DoubleBlockHalf.LOWER) return true;
        BlockState below = l.getBlockState(pos.below());
        return below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    @Override
    public BlockState updateShape(BlockState st, Direction dir, BlockState neighbor, LevelAccessor l, BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = st.getValue(HALF);
        if (dir.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (dir == Direction.UP)) {
            return neighbor.is(this) && neighbor.getValue(HALF) != half ? st : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(st, dir, neighbor, l, pos, neighborPos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new TotemVillageBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(HALF) != DoubleBlockHalf.LOWER) return null;
        return type == NexusMod.TOTEM_VILLAGE_BE.get()
                ? (lvl, p, st, be) -> TotemVillageBlockEntity.serverTick(lvl, p, st, (TotemVillageBlockEntity) be)
                : null;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && level instanceof ServerLevel sl && !state.is(newState.getBlock())) {
            BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            NexusSavedData d = NexusSavedData.get(sl);
            if (d.totemPos == lower.asLong()) {
                d.totemPos = Long.MIN_VALUE; d.totemLevel = 0; d.setDirty();
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        if (level instanceof ServerLevel sl) {
            NexusSavedData d = NexusSavedData.get(sl);
            boolean active = d.totemPos == lower.asLong();
            int lvl = active ? d.totemLevel : 0;
            NexusNetwork.openTotem(sp, lower, lvl, active);
        }
        return InteractionResult.CONSUME;
    }
}
