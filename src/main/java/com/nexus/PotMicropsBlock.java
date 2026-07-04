package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Pot en verre à Microps posé : on voit les Microps capturés s'y balader (renderer). */
public class PotMicropsBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

    public PotMicropsBlock(Properties p) { super(p); }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PotMicropsBlockEntity(pos, state); }

    @Override
    public void playerWillDestroy(Level l, BlockPos pos, BlockState st, Player pl) {
        if (!l.isClientSide && !pl.isCreative() && l.getBlockEntity(pos) instanceof PotMicropsBlockEntity be) {
            ItemStack s = new ItemStack(NexusMod.POT_MICROPS_ITEM.get());
            PotMicropsItem.setMicrops(s, be.getMicrops());
            popResource(l, pos, s);
        }
        super.playerWillDestroy(l, pos, st, pl);
    }

    @Override public ItemStack getCloneItemStack(BlockGetter l, BlockPos pos, BlockState st) {
        ItemStack s = new ItemStack(NexusMod.POT_MICROPS_ITEM.get());
        if (l.getBlockEntity(pos) instanceof PotMicropsBlockEntity be) PotMicropsItem.setMicrops(s, be.getMicrops());
        return s;
    }
}
