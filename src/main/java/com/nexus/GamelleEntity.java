package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Gamelle : entité (≤6 Crocs) qu'on attrape/pose à la pince, même dans le vivarium. Les Microps y mangent. */
public class GamelleEntity extends Entity {
    public static final int MAX = 6;
    private static final EntityDataAccessor<Integer> CROCS = SynchedEntityData.defineId(GamelleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(GamelleEntity.class, EntityDataSerializers.INT);
    public static final String[] TYPE_NOMS = { "Classiques", "au Miel", "Dorés", "Marins" };
    private Player grabber;

    /** Variété d'un item croc (-1 si ce n'en est pas un). */
    public static int typeOf(net.minecraft.world.item.Item it) {
        if (it == NexusMod.CROCS.get()) return 0;
        if (it == NexusMod.CROCS_MIEL.get()) return 1;
        if (it == NexusMod.CROCS_DORE.get()) return 2;
        if (it == NexusMod.CROCS_MARIN.get()) return 3;
        return -1;
    }
    public static net.minecraft.world.item.Item itemOf(int type) {
        return switch (type) { case 1 -> NexusMod.CROCS_MIEL.get(); case 2 -> NexusMod.CROCS_DORE.get(); case 3 -> NexusMod.CROCS_MARIN.get(); default -> NexusMod.CROCS.get(); };
    }
    public int getVariete() { return entityData.get(TYPE); }
    public void setVariete(int t) { entityData.set(TYPE, Math.max(0, Math.min(3, t))); }

    public GamelleEntity(EntityType<? extends GamelleEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData() { entityData.define(CROCS, 0); entityData.define(TYPE, 0); }
    public int getCrocs() { return entityData.get(CROCS); }
    public void setCrocs(int c) { entityData.set(CROCS, Math.max(0, Math.min(MAX, c))); }
    public boolean eatOne() { if (getCrocs() <= 0) return false; setCrocs(getCrocs() - 1); return true; }
    public void setGrabber(Player p) { this.grabber = p; }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean isAttackable() { return true; }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        int variete = typeOf(held.getItem());
        if (variete >= 0) {
            if (!level().isClientSide) {
                if (getCrocs() > 0 && getVariete() != variete) {
                    if (player instanceof ServerPlayer sp) sp.displayClientMessage(Component.literal("§eLa gamelle contient des Crocs " + TYPE_NOMS[getVariete()] + " — vide-la d'abord.").withStyle(ChatFormatting.YELLOW), true);
                } else if (getCrocs() < MAX) {
                    setVariete(variete);
                    setCrocs(getCrocs() + 1);
                    if (!player.isCreative()) held.shrink(1);
                    level().playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.4f, 1.6f);
                    if (player instanceof ServerPlayer sp) sp.displayClientMessage(Component.literal("§7Gamelle (" + TYPE_NOMS[getVariete()] + ") : §f" + getCrocs() + "§7/" + MAX).withStyle(ChatFormatting.GRAY), true);
                } else if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("§eGamelle pleine (" + MAX + ").").withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.isEmpty()) {
            if (!level().isClientSide && player instanceof ServerPlayer sp) {
                String barre = "§a" + "▮".repeat(getCrocs()) + "§8" + "▯".repeat(MAX - getCrocs());
                sp.displayClientMessage(Component.literal("§7Gamelle" + (getCrocs() > 0 ? " §f(" + TYPE_NOMS[getVariete()] + ")" : "") + "§7 : " + barre + " §f" + getCrocs() + "§7/" + MAX
                        + (getCrocs() == 0 ? " §8(clic avec des Crocs pour remplir)" : "")).withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.getItem() instanceof PinceItem && grabber == null) {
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
        if (level().isClientSide) return;
        if (grabber != null) {
            boolean stop = !grabber.isAlive() || distanceTo(grabber) > 8 || !grabber.isUsingItem() || !(grabber.getUseItem().getItem() instanceof PinceItem);
            if (stop) { grabber = null; this.noPhysics = false; onRelease(); }
            else {
                Vec3 t = grabber.getEyePosition().add(grabber.getViewVector(1f).scale(1.5)).add(0, -0.5, 0);
                setNoGravity(true); this.noPhysics = true;
                Vec3 np = position().add(t.subtract(position()).scale(0.45));
                setPos(np.x, np.y, np.z);
                setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    private void onRelease() {
        for (int dy = 1; dy >= -2; dy--) {
            if (level().getBlockState(blockPosition().offset(0, dy, 0)).getBlock() instanceof VivariumBlock) { setNoGravity(true); return; }
        }
        setNoGravity(false);
    }

    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (!level().isClientSide && src.getEntity() != null) {
            spawnAtLocation(new ItemStack(NexusMod.GAMELLE_ITEM.get()));
            if (getCrocs() > 0) spawnAtLocation(new ItemStack(itemOf(getVariete()), getCrocs()));
            discard();
            return true;
        }
        return false;
    }

    @Override protected void readAdditionalSaveData(CompoundTag t) { setCrocs(t.getInt("Crocs")); setVariete(t.getInt("Type")); }
    @Override protected void addAdditionalSaveData(CompoundTag t) { t.putInt("Crocs", getCrocs()); t.putInt("Type", getVariete()); }
}
