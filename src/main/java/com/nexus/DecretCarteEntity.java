package com.nexus;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Carte de décret : flotte au-dessus du Pupitre pendant le tirage du maire.
 *  Clic (droit ou gauche) par le maire/Consul = ce décret est proclamé, les autres se dissipent.
 *  Expire au bout de 60 s si personne ne choisit (le cooldown n'est PAS consommé). */
public class DecretCarteEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_DECRET =
            SynchedEntityData.defineId(DecretCarteEntity.class, EntityDataSerializers.INT);
    private static final int EXPIRE_TICKS = 1200;
    private int vie = 0;

    public DecretCarteEntity(EntityType<? extends DecretCarteEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public void setDecret(int id) { entityData.set(DATA_DECRET, id); }
    public int getDecret() { return entityData.get(DATA_DECRET); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        vie++;
        if (vie % 6 == 0)
            sl.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 0.6, getZ(), 3, 0.25, 0.3, 0.25, 0.4);
        if (vie > EXPIRE_TICKS) {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 8, 0.2, 0.2, 0.2, 0.02);
            discard();
        }
    }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (!level().isClientSide && p instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND)
            NexusDecret.choisitCarte(sp, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Le clic gauche compte aussi comme un choix (mais ne détruit jamais la carte). */
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (!level().isClientSide && src.getEntity() instanceof ServerPlayer sp)
            NexusDecret.choisitCarte(sp, this);
        return false;
    }

    @Override public boolean isPickable() { return true; }
    @Override public float getPickRadius() { return 0.35f; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 64 * 64; }

    @Override protected void defineSynchedData() { entityData.define(DATA_DECRET, 0); }

    @Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        setDecret(tag.getInt("decret"));
        vie = tag.getInt("vie");
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        tag.putInt("decret", getDecret());
        tag.putInt("vie", vie);
    }
}
