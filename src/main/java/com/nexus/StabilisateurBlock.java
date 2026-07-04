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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Stabilisateur de Corruption : machine avec un trou central. Près d'une corruption, il y capture un bloc de Corruption (récupérable au clic droit). */
public class StabilisateurBlock extends BaseEntityBlock {
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public StabilisateurBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FILLED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FILLED); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StabilisateurBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == NexusMod.STABILISATEUR_BE.get()
                ? (lvl, p, st, be) -> StabilisateurBlockEntity.serverTick(lvl, p, st, (StabilisateurBlockEntity) be)
                : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        StabilisateurBlockEntity be = level.getBlockEntity(pos) instanceof StabilisateurBlockEntity s ? s : null;
        boolean distilling = be != null && be.isDistilling();

        if (sp.isShiftKeyDown()) {
            boolean charged = state.getValue(FILLED) || distilling;
            ItemStack machine = new ItemStack(charged ? NexusMod.STABILISATEUR_CHARGE.get() : NexusMod.STABILISATEUR_ITEM.get());
            if (be != null) {
                net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
                tag.putInt("uses", be.usesLeft());
                net.minecraft.world.item.BlockItem.setBlockEntityData(machine, NexusMod.STABILISATEUR_BE.get(), tag);
            }
            if (!sp.getInventory().add(machine)) sp.drop(machine, false);
            level.removeBlock(pos, false);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1f);
            sp.displayClientMessage(Component.literal(charged ? "§5Stabilisateur chargé récupéré (corruption conservée)." : "§7Stabilisateur récupéré.")
                    .withStyle(charged ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }

        if (distilling) {
            sp.displayClientMessage(Component.literal("§dDistillation en cours… " + be.distillProgressPercent() + "%").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return InteractionResult.CONSUME;
        }

        if (state.getValue(FILLED)) {
            ItemStack held = sp.getItemInHand(hand);
            if (StabilisateurBlockEntity.isCatalyst(held) && be != null) {
                if (!sp.getAbilities().instabuild) held.shrink(1);
                be.startDistilling();
                level.playSound(null, pos, SoundEvents.CONDUIT_ACTIVATE, SoundSource.BLOCKS, 0.7f, 1.2f);
                sp.displayClientMessage(Component.literal("§b✦ Distillation lancée (4 min). Utilisations restantes : " + be.usesLeft()).withStyle(ChatFormatting.AQUA), true);
            } else {
                sp.displayClientMessage(Component.literal("§dChargé. Insère un §bCœur de mer§d, une §bPerle de l'Ender§d ou un §bDiamant§d pour distiller (1 à 3 Essences).").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        } else {
            sp.displayClientMessage(Component.literal("§7Place-le à côté d'une corruption : il l'aspirera (et bloque sa propagation autour).").withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && level instanceof net.minecraft.server.level.ServerLevel sl && !state.is(newState.getBlock())) {
            NexusSavedData d = NexusSavedData.get(sl);
            if (d.stabilizers.remove(pos.asLong())) d.setDirty();
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
