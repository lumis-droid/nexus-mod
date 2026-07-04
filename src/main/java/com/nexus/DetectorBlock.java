package com.nexus;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class DetectorBlock extends Block implements EntityBlock {
    public DetectorBlock(Properties p) { super(p); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new DetectorBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, NexusMod.DETECTOR_BE.get(), DetectorBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof DetectorBlockEntity be)) return;
        BlockState below = level.getBlockState(pos.below());
        if (!below.isAir() && !(below.getBlock() instanceof DetectorBlock))
            be.disguiseId = BuiltInRegistries.BLOCK.getKey(below.getBlock()).toString();
        be.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
    }

    @Override
    public BlockState getAppearance(BlockState state, BlockAndTintGetter level, BlockPos pos, Direction side, @Nullable BlockState queryState, @Nullable BlockPos queryPos) {
        if (level.getBlockEntity(pos) instanceof DetectorBlockEntity be) {
            Block b = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.tryParse(be.disguiseId)).orElse(null);
            if (b != null && !(b instanceof DetectorBlock)) return b.defaultBlockState();
        }
        return state;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof DetectorBlockEntity be)) return InteractionResult.PASS;
        if (!player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("message.nexus.admin_only").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof SpawnEggItem egg) {
            EntityType<?> type = egg.getType(held.getTag());
            be.mobId = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            be.setChanged();
            player.displayClientMessage(Component.translatable("message.nexus.detector_mob", be.mobId).withStyle(ChatFormatting.GREEN), true);
        } else if (player.isShiftKeyDown()) {
            be.radius = be.radius >= 8 ? 3 : (be.radius >= 5 ? 8 : 5);
            be.setChanged();
            player.displayClientMessage(Component.translatable("message.nexus.detector_radius", be.radius).withStyle(ChatFormatting.AQUA), true);
        } else {
            player.displayClientMessage(Component.translatable("message.nexus.detector_info", be.mobId, be.radius, be.count).withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResult.CONSUME;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    protected static <E extends BlockEntity, A extends BlockEntity> BlockEntityTicker<A> createTickerHelper(
            BlockEntityType<A> type, BlockEntityType<E> expected, BlockEntityTicker<? super E> ticker) {
        return expected == type ? (BlockEntityTicker<A>) ticker : null;
    }
}
