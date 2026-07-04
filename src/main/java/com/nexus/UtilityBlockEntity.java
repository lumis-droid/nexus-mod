package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** BlockEntity partagé des utilitaires : stocke les Crocs du distributeur et applique les effets par tick. */
public class UtilityBlockEntity extends BlockEntity {
    public static final int CROCS_MAX = 128;
    private int crocs = 0;

    public UtilityBlockEntity(BlockPos p, BlockState s) { super(NexusMod.UTILITY_BE.get(), p, s); }

    public int getCrocs() { return crocs; }
    public void addCrocs(int n) { crocs = Math.min(CROCS_MAX, crocs + n); setChanged(); }

    @Override protected void saveAdditional(CompoundTag t) { super.saveAdditional(t); t.putInt("Crocs", crocs); }
    @Override public void load(CompoundTag t) { super.load(t); crocs = t.getInt("Crocs"); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, UtilityBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || !(state.getBlock() instanceof UtilityBlock ub)) return;
        long t = level.getGameTime();
        switch (ub.kind) {
            case DISTRIBUTEUR -> {
                if (t % 40 == 0 && be.crocs > 0) {
                    for (GamelleEntity g : level.getEntitiesOfClass(GamelleEntity.class, new AABB(pos).inflate(5))) {
                        if (g.getCrocs() < GamelleEntity.MAX) { g.setCrocs(g.getCrocs() + 1); be.crocs--; be.setChanged(); break; }
                    }
                }
            }
            case LAMPE -> {
                if (t % 60 == 0)
                    for (Microbe m : level.getEntitiesOfClass(Microbe.class, new AABB(pos).inflate(6)))
                        m.lampGlow(140);
            }
            case INCUBATEUR -> {
                if (t % 20 == 0)
                    for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4)))
                        if (ie.isAlive() && ie.getItem().getItem() instanceof OeufMicropItem) {
                            if (OeufMicropItem.incubate(sl, ie, 60)) break;
                        }
            }
            case FERTILITE -> {
                if (t % 20 == 0)
                    for (Microbe m : level.getEntitiesOfClass(Microbe.class, new AABB(pos).inflate(5)))
                        m.boostFertility();
            }
        }
    }
}
