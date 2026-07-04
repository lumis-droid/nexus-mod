package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

public class MerchantVillager extends Villager {
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(MerchantVillager.class, EntityDataSerializers.INT);
    private BlockPos corePos;

    @Override protected void defineSynchedData() { super.defineSynchedData(); this.entityData.define(SKIN, 0); }
    public void setSkin(int i) { this.entityData.set(SKIN, i); }
    public int getSkin() { return this.entityData.get(SKIN); }

    public MerchantVillager(EntityType<? extends Villager> type, Level level) { super(type, level); }

    public void setCore(BlockPos p) { this.corePos = p; }

    @Override protected void updateTrades() { }

    @Override
    public MerchantOffers getOffers() {
        if (this.offers == null) rebuildOffers();
        return this.offers;
    }

    public void rebuildOffers() {
        MerchantOffers o = new MerchantOffers();
        if (!level().isClientSide && corePos != null && level().getBlockEntity(corePos) instanceof StandCoreBlockEntity be)
            be.fillOffers(o);
        this.offers = o;
    }

    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(net.minecraft.world.entity.Entity e) { }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed(net.minecraft.world.entity.player.Player p) { return false; }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (NexusConfig.MERCHANT_INVULNERABLE.get()) return false;
        return super.hurt(src, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (corePos != null) tag.putLong("nexus_core", corePos.asLong());
        tag.putInt("nexus_skin", getSkin());
    }
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("nexus_core")) corePos = BlockPos.of(tag.getLong("nexus_core"));
        if (tag.contains("nexus_skin")) setSkin(tag.getInt("nexus_skin"));
    }
}
