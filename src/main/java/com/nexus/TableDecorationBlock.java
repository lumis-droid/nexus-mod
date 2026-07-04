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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** Table de décoration : Maj+clic droit choisit la déco, clic droit avec une Pièce gluante la fabrique. */
public class TableDecorationBlock extends BaseEntityBlock {
    public static final String[] NAMES = { "Maison", "Arbre", "Rocher", "Plage", "Fontaine", "Toboggan", "Champignon lumineux" };
    /** Variante réelle de chaque choix (4-6 = anciens sols, remplacés par les Kits). */
    public static final int[] CHOICE_IDS = { 0, 1, 2, 3, 7, 8, 9 };

    private static final net.minecraft.world.phys.shapes.VoxelShape FORME = net.minecraft.world.level.block.Block.box(0, 0, 0, 16, 14, 16);

    public TableDecorationBlock(Properties p) { super(p); }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TableDecorationBlockEntity(pos, state); }
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter g, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
        return FORME;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp) || !(level.getBlockEntity(pos) instanceof TableDecorationBlockEntity be)) return InteractionResult.SUCCESS;

        if (player.getItemInHand(hand).is(NexusMod.PIECE_GLUANTE.get())) {
            fabriquer(sl, pos, sp, be.getSelected());
            return InteractionResult.CONSUME;
        }
        NexusNetwork.openDeco(sp, pos, be.getSelected());
        return InteractionResult.CONSUME;
    }

    /** Fabrique la déco choisie sur la table (1 Pièce gluante prise dans l'inventaire).
     *  Utilisé par le clic direct ET par le bouton « Fabriquer » de l'interface. */
    static boolean fabriquer(ServerLevel sl, BlockPos pos, ServerPlayer sp, int choix) {
        if (!sl.getEntitiesOfClass(DecorationEntity.class, new AABB(pos.above()).inflate(0.5)).isEmpty()) {
            sp.displayClientMessage(Component.literal("§7Reprends d'abord la décoration posée sur la table (à la pince).").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (!sp.isCreative()) {
            ItemStack piece = ItemStack.EMPTY;
            var inv = sp.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++)
                if (inv.getItem(i).is(NexusMod.PIECE_GLUANTE.get())) { piece = inv.getItem(i); break; }
            if (piece.isEmpty()) {
                sp.displayClientMessage(Component.literal("§eIl te faut une §fPièce gluante§e pour fabriquer.").withStyle(ChatFormatting.YELLOW), true);
                return false;
            }
            piece.shrink(1);
        }
        DecorationEntity d = NexusMod.DECORATION.get().create(sl);
        if (d == null) return false;
        d.setVariant(CHOICE_IDS[choix]);
        d.setNoGravity(true);
        d.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, sl.random.nextFloat() * 360f, 0);
        sl.addFreshEntity(d);
        sl.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7f, 1.3f);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 8, 0.25, 0.2, 0.25, 0.0);
        sp.displayClientMessage(Component.literal("§a✦ " + NAMES[choix] + " fabriquée (prends-la à la pince).").withStyle(ChatFormatting.GREEN), true);
        return true;
    }
}
