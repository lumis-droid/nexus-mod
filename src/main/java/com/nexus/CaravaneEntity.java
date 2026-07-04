package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Le chariot de la caravane : un VRAI véhicule qui roule. Garé au village, on clique pour investir ;
 *  à 20h il s'ébranle et part rouler vers l'horizon (roues animées, poussière), puis se dissipe.
 *  Au retour, il réapparaît au loin et revient se garer tout seul. Invulnérable. */
public class CaravaneEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_CHARGE =
            SynchedEntityData.defineId(CaravaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ROULE =
            SynchedEntityData.defineId(CaravaneEntity.class, EntityDataSerializers.BOOLEAN);

    private int mode = 0;
    private BlockPos cible = null;
    private int patience = 0;
    private net.minecraft.world.phys.Vec3 dernierePos = net.minecraft.world.phys.Vec3.ZERO;
    private int blocage = 0;
    private int essais = 0;

    public CaravaneEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setMaxUpStep(1.2f);
        getNavigation().setCanFloat(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_CHARGE, 0);
        entityData.define(DATA_ROULE, false);
    }

    public void setCharge(int c) { entityData.set(DATA_CHARGE, c); }
    public int getCharge() { return entityData.get(DATA_CHARGE); }
    public boolean roule() { return entityData.get(DATA_ROULE); }

    /** Départ à 20h : cap vers l'horizon, puis dissipation. */
    public void partir() {
        if (!(level() instanceof ServerLevel sl)) return;
        double a = sl.random.nextDouble() * Math.PI * 2;
        int x = (int) (getX() + Math.cos(a) * 70), z = (int) (getZ() + Math.sin(a) * 70);
        cible = new BlockPos(x, sl.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        mode = 1;
        patience = 0;
        entityData.set(DATA_ROULE, true);
        getNavigation().moveTo(cible.getX(), cible.getY(), cible.getZ(), 1.0);
        sl.playSound(null, blockPosition(), SoundEvents.HORSE_GALLOP, SoundSource.NEUTRAL, 1.2f, 0.8f);
    }

    /** Retour : roule jusqu'au garage puis se gare. */
    public void revenir(BlockPos garage) {
        cible = garage;
        mode = 2;
        patience = 0;
        entityData.set(DATA_ROULE, true);
        getNavigation().moveTo(garage.getX(), garage.getY(), garage.getZ(), 1.0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || mode == 0 || cible == null) return;
        patience++;

        if (position().distanceToSqr(dernierePos) < 0.003) blocage++;
        else { blocage = 0; dernierePos = position(); }

        if (getNavigation().isDone() || blocage > 25) {
            blocage = 0;
            essais++;
            net.minecraft.world.phys.Vec3 dir = new net.minecraft.world.phys.Vec3(
                    cible.getX() + 0.5 - getX(), 0, cible.getZ() + 0.5 - getZ());
            if (dir.length() > 0.01) dir = dir.normalize();
            if (essais % 4 == 0) {
                int hx = (int) Math.round(getX() + dir.x * 4), hz = (int) Math.round(getZ() + dir.z * 4);
                int hy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, hx, hz);
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 12, 0.5, 0.3, 0.5, 0.02);
                teleportTo(hx + 0.5, hy, hz + 0.5);
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 12, 0.5, 0.3, 0.5, 0.02);
            } else {
                double sx = getX() + dir.x * 12, sz = getZ() + dir.z * 12;
                int sy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) sx, (int) sz);
                getNavigation().moveTo(sx, sy, sz, 1.15);
            }
        }

        if (tickCount % 6 == 0)
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 2, 0.4, 0.05, 0.4, 0.01);
        if (tickCount % 18 == 0)
            sl.playSound(null, blockPosition(), SoundEvents.WOOD_STEP, SoundSource.NEUTRAL, 0.8f, 0.6f);

        double dist2 = blockPosition().distSqr(cible);
        if (mode == 1 && (dist2 < 25 || patience > 1600)) {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 25, 0.6, 0.6, 0.6, 0.03);
            discard();
        } else if (mode == 2 && (dist2 < 9 || patience > 3000)) {
            if (patience > 3000) teleportTo(cible.getX() + 0.5, cible.getY(), cible.getZ() + 0.5);
            mode = 0;
            essais = 0;
            entityData.set(DATA_ROULE, false);
            getNavigation().stop();
            sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 1f, 0.8f);
            cible = null;
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND && mode == 0)
            NexusVillage.interactChariot(sp);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public boolean hurt(DamageSource src, float amount) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(net.minecraft.world.entity.Entity e) { }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed(Player p) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("mode", mode);
        tag.putInt("charge", getCharge());
        if (cible != null) tag.putLong("cible", cible.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        mode = tag.getInt("mode");
        setCharge(tag.getInt("charge"));
        cible = tag.contains("cible") ? BlockPos.of(tag.getLong("cible")) : null;
        entityData.set(DATA_ROULE, mode != 0);
    }
}
