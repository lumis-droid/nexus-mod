package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Le cœur de la Fonderie ardente : on le charge d'Éclats ardents (40 max), et un LEVIER
 *  actionné sur ses flancs déclenche la coulée — 10 éclats + 1 seau de lave du Réservoir
 *  au-dessus, versés dans le Porte-motif en dessous. */
public class FonderieFondeurBlock extends BaseEntityBlock {
    public static final BooleanProperty ALLUME = BooleanProperty.create("allume");

    public FonderieFondeurBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(ALLUME, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ALLUME); }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FonderieFondeurBlockEntity(pos, state); }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FonderieFondeurBlockEntity be)) return InteractionResult.PASS;
        ItemStack main = p.getItemInHand(hand);

        if (main.is(NexusMod.ECLAT_ARDENT.get())) {
            int place = FonderieFondeurBlockEntity.CAP - be.eclats;
            if (place <= 0) {
                p.displayClientMessage(Component.literal("§6⚒ §7Le fondeur est plein (§6" + FonderieFondeurBlockEntity.CAP + "§7 éclats)."), true);
                return InteractionResult.CONSUME;
            }
            int pris = Math.min(place, main.getCount());
            main.shrink(pris);
            be.eclats += pris;
            be.setChanged();
            level.setBlock(pos, state.setValue(ALLUME, true), 3);
            level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.8f, 1.2f);
            p.displayClientMessage(Component.literal("§6⚒ §7Fondeur : §6" + be.eclats + "/" + FonderieFondeurBlockEntity.CAP
                    + " §7éclats ardents (§610§7 par coulée)."), true);
            return InteractionResult.CONSUME;
        }
        if (NexusNyoxite.estCatalyseur(main)) {
            if (!be.catalyseur.isEmpty()) {
                p.displayClientMessage(Component.literal("§6⚒ §7Une strate attend déjà : §d"
                        + be.catalyseur.getHoverName().getString() + "§7 (sneak à vide pour la reprendre)."), true);
                return InteractionResult.CONSUME;
            }
            be.catalyseur = main.split(1);
            be.setChanged();
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1f, 1.2f);
            p.displayClientMessage(Component.literal("§6⚒ §7Strate chargée : §d" + be.catalyseur.getHoverName().getString()
                    + "§7. Levier pour la couler dans le Motif : nyoxite."), true);
            return InteractionResult.CONSUME;
        }
        if (p.isShiftKeyDown() && main.isEmpty() && (be.eclats > 0 || !be.catalyseur.isEmpty())) {
            if (!be.catalyseur.isEmpty()) {
                Block.popResource(level, pos.above(), be.catalyseur);
                be.catalyseur = ItemStack.EMPTY;
            }
            if (be.eclats > 0) {
                Block.popResource(level, pos.above(), new ItemStack(NexusMod.ECLAT_ARDENT.get(), be.eclats));
                be.eclats = 0;
            }
            be.setChanged();
            level.setBlock(pos, state.setValue(ALLUME, false), 3);
            p.displayClientMessage(Component.literal("§6⚒ §7Contenu du fondeur récupéré."), true);
            return InteractionResult.CONSUME;
        }
        p.displayClientMessage(Component.literal("§6⚒ " + be.statut((net.minecraft.server.level.ServerLevel) level, pos)), true);
        return InteractionResult.CONSUME;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        if (level.isClientSide) return;
        if (!(level.getBlockEntity(pos) instanceof FonderieFondeurBlockEntity be)) return;
        boolean signal = level.hasNeighborSignal(pos);
        if (signal && !be.signalPrecedent) be.leverActionne((net.minecraft.server.level.ServerLevel) level, pos);
        be.signalPrecedent = signal;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FonderieFondeurBlockEntity be) {
            if (be.eclats > 0) Block.popResource(level, pos, new ItemStack(NexusMod.ECLAT_ARDENT.get(), be.eclats));
            if (!be.catalyseur.isEmpty()) Block.popResource(level, pos, be.catalyseur);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
