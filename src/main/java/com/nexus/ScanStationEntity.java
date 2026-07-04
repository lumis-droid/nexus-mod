package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Station de scan : appareil posable dans l'enclos (déplaçable à la pince). Un Microp dessus + clic = fiche complète. */
public class ScanStationEntity extends Entity {
    private Player grabber;

    public ScanStationEntity(EntityType<? extends ScanStationEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData() {}
    public void setGrabber(Player p) { this.grabber = p; }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean isAttackable() { return true; }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof PinceItem && grabber == null) {
            if (!player.isShiftKeyDown()) return InteractionResult.PASS;
            if (!level().isClientSide) { grabber = player; this.noPhysics = true; setNoGravity(true); }
            player.startUsingItem(hand);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.isEmpty()) {
            if (!level().isClientSide && player instanceof ServerPlayer sp) {
                java.util.List<Microbe> around = level().getEntitiesOfClass(Microbe.class, getBoundingBox().inflate(5.0, 2.0, 5.0));
                around.sort(java.util.Comparator.comparingDouble(this::distanceToSqr));
                if (around.isEmpty()) {
                    sp.displayClientMessage(Component.literal("§7Aucun Microp à portée de la station (5 blocs).").withStyle(ChatFormatting.GRAY), true);
                } else if (around.size() == 1) {
                    NexusNetwork.openScan(sp, around.get(0));
                    if (around.get(0).getMicropLevel() >= Microbe.MAX_LEVEL) Objectifs.inc(sp, "scan_lvl10", 1);
                    level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.9f);
                } else {
                    NexusNetwork.openScanList(sp, around);
                    level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.9f);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (grabber != null) {
            boolean stop = !grabber.isAlive() || distanceTo(grabber) > 8 || !grabber.isUsingItem() || !(grabber.getUseItem().getItem() instanceof PinceItem);
            if (stop) { grabber = null; this.noPhysics = false; onRelease(); }
            else {
                Vec3 t = grabber.getEyePosition().add(grabber.getViewVector(1f).scale(1.5)).add(0, -0.5, 0);
                setNoGravity(true); this.noPhysics = true;
                Vec3 np = position().add(t.subtract(position()).scale(0.45));
                setPos(np.x, np.y, np.z); setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    private void onRelease() {
        for (int dy = 1; dy >= -2; dy--)
            if (level().getBlockState(blockPosition().offset(0, dy, 0)).getBlock() instanceof VivariumBlock) { setNoGravity(true); return; }
        setNoGravity(false);
    }

    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (!level().isClientSide && src.getEntity() != null) {
            spawnAtLocation(new ItemStack(NexusMod.STATION_SCAN_ITEM.get()));
            discard();
            return true;
        }
        return false;
    }

    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
}
