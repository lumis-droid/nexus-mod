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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Le haut de la Fonderie ardente : on y verse des seaux de lave (4 max), qui alimente
 *  le Fondeur placé juste en dessous. Chaque coulée consomme 1 seau. */
public class FonderieReservoirBlock extends Block {
    public static final IntegerProperty NIVEAU = IntegerProperty.create("niveau", 0, 4);
    public static final int MAX = 4;

    public FonderieReservoirBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(NIVEAU, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(NIVEAU); }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack main = p.getItemInHand(hand);
        int niveau = state.getValue(NIVEAU);
        if (main.is(Items.LAVA_BUCKET)) {
            if (niveau >= MAX) {
                p.displayClientMessage(Component.literal("§6⚒ §7Le réservoir est déjà plein."), true);
                return InteractionResult.CONSUME;
            }
            if (!p.isCreative()) p.setItemInHand(hand, new ItemStack(Items.BUCKET));
            level.setBlock(pos, state.setValue(NIVEAU, niveau + 1), 3);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.8f, 1f);
            p.displayClientMessage(Component.literal("§6⚒ §7Réservoir : §6" + (niveau + 1) + "/" + MAX + " §7seaux de lave."), true);
            return InteractionResult.CONSUME;
        }
        p.displayClientMessage(Component.literal("§6⚒ §7Réservoir : §6" + niveau + "/" + MAX
                + " §7seaux. Versez de la lave au seau, le Fondeur se place en dessous."), true);
        return InteractionResult.CONSUME;
    }
}
