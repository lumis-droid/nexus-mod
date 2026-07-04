package com.nexus;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Décoration de vivarium : entité statique qu'on attrape/déplace à la pince et qu'on pose dans un vivarium (≥5 blocs). */
public class DecorationEntity extends Entity {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(DecorationEntity.class, EntityDataSerializers.INT);
    public static final int VARIANTS = 10;
    private Player grabber;

    public DecorationEntity(EntityType<? extends DecorationEntity> type, Level level) { super(type, level); this.noPhysics = false; }

    @Override protected void defineSynchedData() { entityData.define(VARIANT, 0); }
    public int getVariant() { return entityData.get(VARIANT); }
    public void setVariant(int v) { entityData.set(VARIANT, ((v % VARIANTS) + VARIANTS) % VARIANTS); }
    public void setGrabber(Player p) { this.grabber = p; }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean isAttackable() { return true; }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand).getItem() instanceof PinceItem && grabber == null) {
            if (!player.isShiftKeyDown()) return InteractionResult.PASS;
            if (!level().isClientSide) { grabber = player; this.noPhysics = true; setNoGravity(true); }
            player.startUsingItem(hand);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (grabber != null) {
                boolean stop = !grabber.isAlive() || distanceTo(grabber) > 8
                        || !grabber.isUsingItem() || !(grabber.getUseItem().getItem() instanceof PinceItem);
                if (stop) { Player g = grabber; grabber = null; onRelease(g); }
                else {
                    Vec3 t = grabber.getEyePosition().add(grabber.getViewVector(1f).scale(1.6)).add(0, -0.4, 0);
                    setNoGravity(true); this.noPhysics = true;
                    Vec3 np = position().add(t.subtract(position()).scale(0.45));
                    setPos(np.x, np.y, np.z);
                    setYRot(grabber.getYRot());
                    setDeltaMovement(Vec3.ZERO);
                }
            }
        }
    }

    private void onRelease(Player g) {
        this.noPhysics = false;
        for (int dy = 1; dy >= -2; dy--) {
            net.minecraft.core.BlockPos p = blockPosition().offset(0, dy, 0);
            if (level().getBlockState(p).getBlock() instanceof VivariumBlock viv) {
                if (viv.clusterSize(level(), p) >= 5) {
                    setNoGravity(true);
                    setDeltaMovement(Vec3.ZERO);
                    return;
                } else {
                    if (g instanceof net.minecraft.server.level.ServerPlayer sp)
                        sp.displayClientMessage(net.minecraft.network.chat.Component.literal("§eIl faut un vivarium d'au moins 5 blocs reliés pour y mettre une déco."), true);
                    moveTo(g.getX(), g.getY(), g.getZ(), getYRot(), 0);
                    return;
                }
            }
        }
        setNoGravity(false);
    }

    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (!level().isClientSide && src.getEntity() != null) { discard(); return true; }
        return false;
    }

    @Override protected void readAdditionalSaveData(CompoundTag t) { setVariant(t.getInt("Variant")); }
    @Override protected void addAdditionalSaveData(CompoundTag t) { t.putInt("Variant", getVariant()); }
}
