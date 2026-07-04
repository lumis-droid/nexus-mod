package com.nexus;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ballon : entité physique légère que l'on pousse (microps qui jouent, joueur qui marche dedans). Roule, gravité. */
public class BallonEntity extends Entity {
    public BallonEntity(EntityType<? extends BallonEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override public boolean isPushable() { return true; }
    @Override public boolean isPickable() { return true; }
    @Override public boolean canBeCollidedWith() { return true; }
    @Override public boolean isAttackable() { return true; }

    @Override
    public void tick() {
        super.tick();
        Vec3 m = getDeltaMovement();
        if (!isNoGravity()) m = m.add(0, -0.04, 0);
        setDeltaMovement(m);
        move(MoverType.SELF, getDeltaMovement());

        Vec3 d = getDeltaMovement();
        boolean ground = onGround();
        double fr = ground ? 0.92 : 0.98;
        double ny = d.y;
        if (ground && ny < 0) ny = -0.0;
        setDeltaMovement(d.x * fr, ny, d.z * fr);

        double h = Math.hypot(getDeltaMovement().x, getDeltaMovement().z);
        if (h > 0.9) { double s = 0.9 / h; setDeltaMovement(getDeltaMovement().x * s, getDeltaMovement().y, getDeltaMovement().z * s); }
        if (h < 0.004 && ground) setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() != null) {
            if (!(source.getEntity() instanceof net.minecraft.world.entity.player.Player p) || !p.isCreative())
                spawnAtLocation(new ItemStack(NexusMod.BALLON_ITEM.get()));
            discard();
            return true;
        }
        return false;
    }

    @Override public boolean isInvulnerableTo(DamageSource s) { return s.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || s.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING); }
}
