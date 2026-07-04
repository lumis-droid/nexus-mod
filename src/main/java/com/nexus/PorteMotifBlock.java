package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Le bas de la Fonderie ardente : la table de coulée. On y pose un motif gravé,
 *  le métal en fusion s'y déverse, on laisse refroidir (ou on trempe à l'eau), on démoule.
 *  Étapes : 0 vide · 1 motif en place · 2 coulée qui refroidit · 3 pièce prête. */
public class PorteMotifBlock extends BaseEntityBlock {
    public static final IntegerProperty ETAPE = IntegerProperty.create("etape", 0, 3);
    private static final VoxelShape FORME = Block.box(0, 0, 0, 16, 13, 16);

    public PorteMotifBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(ETAPE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ETAPE); }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return FORME; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PorteMotifBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, NexusMod.PORTE_MOTIF_BE.get(), PorteMotifBlockEntity::serverTick);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof PorteMotifBlockEntity be)) return InteractionResult.PASS;
        ItemStack main = p.getItemInHand(hand);
        int etape = state.getValue(ETAPE);

        switch (etape) {
            case 0 -> {
                if (main.getItem() instanceof MotifItem) {
                    be.motif = main.split(1);
                    be.setChanged();
                    level.setBlock(pos, state.setValue(ETAPE, 1), 3);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1f, 0.9f);
                    p.displayClientMessage(Component.literal("§6⚒ §7Motif en place : §6"
                            + be.motif.getHoverName().getString() + "§7. Actionnez le levier du fondeur."), true);
                } else {
                    p.displayClientMessage(Component.literal("§6⚒ §7Posez-y un §6motif gravé§7 (motif vierge + objet modèle sur l'établi)."), true);
                }
                return InteractionResult.CONSUME;
            }
            case 1 -> {
                if (main.isEmpty()) {
                    boolean stratesPerdues = !be.strates.isEmpty();
                    if (!p.addItem(be.motif)) Block.popResource(level, pos.above(), be.motif);
                    be.motif = ItemStack.EMPTY;
                    be.strates.clear();
                    be.strateEnCours = "";
                    be.setChanged();
                    level.setBlock(pos, state.setValue(ETAPE, 0), 3);
                    p.displayClientMessage(Component.literal("§6⚒ §7Motif récupéré."
                            + (stratesPerdues ? " §cLes strates déjà figées se sont effritées !" : "")), true);
                } else {
                    String suite = be.motif.getItem() instanceof MotifItem m && m.estNyoxite() && !be.strates.isEmpty()
                            ? " §5(" + be.strates.size() + "/5 strates figées)" : "";
                    p.displayClientMessage(Component.literal("§6⚒ §7Le motif attend sa coulée : chargez le fondeur et actionnez le levier." + suite), true);
                }
                return InteractionResult.CONSUME;
            }
            case 2 -> {
                if (main.is(Items.WATER_BUCKET)) {
                    if (!p.isCreative()) p.setItemInHand(hand, new ItemStack(Items.BUCKET));
                    be.trempe((net.minecraft.server.level.ServerLevel) level, pos);
                    p.displayClientMessage(Component.literal("§6⚒ §bTrempée à l'eau ! §7La pièce est prête."), true);
                } else {
                    p.displayClientMessage(Component.literal("§6⚒ §7Ça refroidit… §6" + (be.refroidit / 20)
                            + " s§7 (ou trempez avec un §bseau d'eau§7)."), true);
                }
                return InteractionResult.CONSUME;
            }
            case 3 -> {
                be.demoule((net.minecraft.server.level.ServerLevel) level, pos, p);
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PorteMotifBlockEntity be && !be.motif.isEmpty())
            Block.popResource(level, pos, be.motif);
        super.onRemove(state, level, pos, newState, moving);
    }
}
