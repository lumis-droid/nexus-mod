package com.nexus;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Bloc "prêt" : rouge par défaut, vert (occupied=true) quand un joueur est dessus. Géré par NexusDuel. */
public class PretBlock extends Block {
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    public PretBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(OCCUPIED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(OCCUPIED);
    }
}
