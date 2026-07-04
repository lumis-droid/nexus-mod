package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stabilisateur de Corruption :
 *  - défensif : enregistre sa position (bloque la propagation de la corruption alentour, géré par CorruptionBlockEntity) ;
 *  - capture : près d'une corruption, il se remplit (FILLED=true) ;
 *  - productif : une fois rempli, on lui insère un Cœur de mer (clic droit) → DISTILLATION de 4 min → 1 Essence Purifiante.
 */
public class StabilisateurBlockEntity extends BlockEntity {
    private static final int CHECK_RANGE = 2;
    public static final int DISTILL_DURATION = 4 * 60 * 20;
    public static final int MAX_USES = 3;
    private static final int OVERLOAD_RADIUS = 4;
    private static final int OVERLOAD_THRESHOLD = 45;
    private static final int OVERLOAD_MAX = 25;

    private int ticks;
    private int overheat;
    /** Progression de distillation : 0 = inactif, sinon nombre de ticks écoulés (1..DISTILL_DURATION). */
    private int distill;
    /** Distillations restantes avant épuisement. */
    private int uses = MAX_USES;

    public StabilisateurBlockEntity(BlockPos p, BlockState s) { super(NexusMod.STABILISATEUR_BE.get(), p, s); }

    public boolean isDistilling() { return distill > 0; }
    public int distillProgressPercent() { return Math.min(100, distill * 100 / DISTILL_DURATION); }
    public int usesLeft() { return uses; }

    /** Catalyseurs acceptés pour lancer une distillation. */
    public static boolean isCatalyst(net.minecraft.world.item.ItemStack s) {
        return s.is(net.minecraft.world.item.Items.HEART_OF_THE_SEA)
                || s.is(net.minecraft.world.item.Items.ENDER_PEARL)
                || s.is(net.minecraft.world.item.Items.DIAMOND);
    }

    /** Démarre la distillation (le catalyseur a déjà été consommé par le bloc). */
    public void startDistilling() { distill = 1; setChanged(); }

    public static void serverTick(Level lvl, BlockPos pos, BlockState st, StabilisateurBlockEntity be) {
        if (!(lvl instanceof ServerLevel sl)) return;
        NexusSavedData data = NexusSavedData.get(sl);
        if (data.stabilizers.add(pos.asLong())) data.setDirty();

        be.ticks++;
        boolean second = be.ticks % 20 == 0;

        if (second) {
            int near = countCorruptionNear(sl, pos);
            if (near >= OVERLOAD_THRESHOLD) {
                be.overheat++;
                sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 2, 0.25, 0.2, 0.25, 0.0);
                if (be.overheat % 5 == 0)
                    sl.playSound(null, pos, SoundEvents.CONDUIT_AMBIENT_SHORT, SoundSource.BLOCKS, 0.7f, 0.6f);
                if (be.overheat >= OVERLOAD_MAX) { overload(sl, pos, data); return; }
            } else if (be.overheat > 0) {
                be.overheat--;
            }
        }

        if (be.distill > 0) {
            be.distill++;
            if (be.distill % 6 == 0)
                sl.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 2, 0.18, 0.2, 0.18, 0.01);
            if (be.distill % 40 == 0)
                sl.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.4f, 0.8f);
            if (be.distill >= DISTILL_DURATION) {
                be.distill = 0;
                int amount = 1 + sl.random.nextInt(3);
                ItemEntity drop = new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                        new ItemStack(NexusMod.ESSENCE_PURIFIANTE.get(), amount));
                drop.setDefaultPickUpDelay();
                sl.addFreshEntity(drop);
                sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.05);
                sl.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.4f);
                be.uses--;
                if (be.uses <= 0) {
                    sl.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.02);
                    sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1f, 0.6f);
                    sl.destroyBlock(pos, false);
                } else {
                    sl.setBlock(pos, st.setValue(StabilisateurBlock.FILLED, false), 3);
                }
            }
            be.setChanged();
            return;
        }

        if (!second) return;

        if (st.getValue(StabilisateurBlock.FILLED)) {
            sl.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.01);
            return;
        }

        if (corruptionNear(sl, pos)) {
            sl.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.25, 0.3, 0.25, 0.02);
            if (sl.random.nextInt(12) == 0) {
                sl.setBlock(pos, st.setValue(StabilisateurBlock.FILLED, true), 3);
                sl.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 25, 0.3, 0.4, 0.3, 0.18);
                sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9f, 0.7f);
            }
        }
    }

    /** Compte les blocs corrompus autour (pour la surcharge). */
    private static int countCorruptionNear(ServerLevel sl, BlockPos pos) {
        NexusSavedData d = NexusSavedData.get(sl);
        int c = 0;
        for (int x = -OVERLOAD_RADIUS; x <= OVERLOAD_RADIUS; x++)
            for (int y = -OVERLOAD_RADIUS; y <= OVERLOAD_RADIUS; y++)
                for (int z = -OVERLOAD_RADIUS; z <= OVERLOAD_RADIUS; z++)
                    if (d.corrupted.containsKey(pos.offset(x, y, z).asLong())) c++;
        return c;
    }

    /** Surcharge : la machine explose et relâche une vague de corruption. */
    private static void overload(ServerLevel sl, BlockPos pos, NexusSavedData data) {
        for (int i = 0; i < 14; i++) {
            BlockPos t = pos.offset(sl.random.nextInt(7) - 3, sl.random.nextInt(5) - 2, sl.random.nextInt(7) - 3);
            if (t.equals(pos) || data.corrupted.containsKey(t.asLong())) continue;
            BlockState s = sl.getBlockState(t);
            if (s.isAir() || s.is(NexusMod.CORRUPTION.get()) || s.getDestroySpeed(sl, t) < 0
                    || !s.getFluidState().isEmpty() || sl.getBlockEntity(t) != null) continue;
            data.corrupted.put(t.asLong(), net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(s.getBlock()).toString());
        }
        data.setDirty();
        sl.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 80, 1.4, 0.9, 1.4, 0.5);
        sl.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.3f, 0.6f);
        sl.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.0f, Level.ExplosionInteraction.NONE);
        sl.destroyBlock(pos, false);
    }

    private static boolean corruptionNear(ServerLevel sl, BlockPos pos) {
        NexusSavedData d = NexusSavedData.get(sl);
        for (int x = -CHECK_RANGE; x <= CHECK_RANGE; x++)
            for (int y = -CHECK_RANGE; y <= CHECK_RANGE; y++)
                for (int z = -CHECK_RANGE; z <= CHECK_RANGE; z++) {
                    BlockPos p = pos.offset(x, y, z);
                    if (sl.getBlockState(p).is(NexusMod.CORRUPTION.get()) || d.corrupted.containsKey(p.asLong())) return true;
                }
        return false;
    }

    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putInt("distill", distill); tag.putInt("uses", uses); }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        distill = tag.getInt("distill");
        if (tag.contains("uses")) uses = tag.getInt("uses");
    }
}
