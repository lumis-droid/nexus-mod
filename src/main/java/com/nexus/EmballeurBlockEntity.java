package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Cycle d'EMBALLAGE de l'Emballeur : 3 s de machine qui tambourine, puis la caisse pleine jaillit du trou. */
public class EmballeurBlockEntity extends BlockEntity {
    public static final int DUREE = 60;
    private ItemStack pending = ItemStack.EMPTY;
    private int timer;

    public EmballeurBlockEntity(BlockPos p, BlockState s) { super(NexusMod.EMBALLEUR_BE.get(), p, s); }

    /** Lance le cycle (appelé quand le Microp est déposé dans le trou). */
    public void startPacking(ItemStack caisse) {
        this.pending = caisse;
        this.timer = DUREE;
        setChanged();
    }
    public boolean isPacking() { return !pending.isEmpty(); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EmballeurBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || be.pending.isEmpty()) return;
        be.timer--;
        if (be.timer % 20 == 0)
            sl.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.8f, 0.8f + (DUREE - be.timer) / 100f);
        if (be.timer % 8 == 0) {
            sl.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 6, 0.28, 0.1, 0.28, 0.08);
            sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 2, 0.2, 0.05, 0.2, 0.01);
        }
        if (be.timer > 0) return;
        sl.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.9f, 1.3f);
        sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.4f);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 10, 0.25, 0.2, 0.25, 0.0);
        net.minecraft.world.entity.item.ItemEntity ie = new net.minecraft.world.entity.item.ItemEntity(
                sl, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5, be.pending);
        ie.setDeltaMovement(0, 0.28, 0);
        sl.addFreshEntity(ie);
        be.pending = ItemStack.EMPTY;
        be.setChanged();
        sl.setBlock(pos, state.setValue(EmballeurBlock.PACKING, false).setValue(EmballeurBlock.LOADED, false), 3);
    }

    @Override protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        if (!pending.isEmpty()) { t.put("Pending", pending.save(new CompoundTag())); t.putInt("Timer", timer); }
    }
    @Override public void load(CompoundTag t) {
        super.load(t);
        pending = t.contains("Pending") ? ItemStack.of(t.getCompound("Pending")) : ItemStack.EMPTY;
        timer = t.getInt("Timer");
    }
}
