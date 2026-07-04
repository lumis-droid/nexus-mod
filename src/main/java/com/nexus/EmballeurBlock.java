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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Emballeur : charge une Caisse vide, dépose un Microp dans le trou → cycle d'emballage de 3 s,
 *  puis la Caisse pleine jaillit du dessus. */
public class EmballeurBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
    public static final BooleanProperty LOADED = BooleanProperty.create("loaded");
    public static final BooleanProperty PACKING = BooleanProperty.create("packing");

    public EmballeurBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(LOADED, false).setValue(PACKING, false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LOADED, PACKING); }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new EmballeurBlockEntity(pos, state); }

    @Override
    public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
            Level l, BlockState s, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return l.isClientSide || type != NexusMod.EMBALLEUR_BE.get() ? null
                : (lvl, pos, st, be) -> EmballeurBlockEntity.serverTick(lvl, pos, st, (EmballeurBlockEntity) be);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ServerPlayer sp = player instanceof ServerPlayer s ? s : null;
        if (state.getValue(PACKING)) { msg(sp, "§7La machine emballe… §epatiente 3 secondes !"); return InteractionResult.CONSUME; }

        if (held.getItem() == NexusMod.CAISSE_ITEM.get() && CaisseItem.isEmpty(held)) {
            if (state.getValue(LOADED)) { msg(sp, "§7Une caisse est déjà chargée."); return InteractionResult.CONSUME; }
            if (sp == null || !sp.isCreative()) held.shrink(1);
            level.setBlock(pos, state.setValue(LOADED, true), 3);
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7f, 1f);
            msg(sp, "§aCaisse vide chargée. Attrape un Microp à la §fPince§a et dépose-le sur l'emballeur.");
            return InteractionResult.CONSUME;
        }
        if (held.isEmpty() && state.getValue(LOADED) && player.isShiftKeyDown()) {
            level.setBlock(pos, state.setValue(LOADED, false), 3);
            net.minecraft.world.level.block.Block.popResource(level, pos, new ItemStack(NexusMod.CAISSE_ITEM.get()));
            return InteractionResult.CONSUME;
        }

        msg(sp, state.getValue(LOADED)
                ? "§7Caisse chargée. Attrape un Microp avec la §fPince§7 et dépose-le ici (relâche le clic dessus)."
                : "§7Clic droit avec une §fCaisse vide§7 pour la charger.");
        return InteractionResult.CONSUME;
    }

    private static void msg(ServerPlayer sp, String s) { if (sp != null) sp.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.WHITE), true); }
}
