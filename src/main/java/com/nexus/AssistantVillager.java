package com.nexus;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Kaelen, « l'Assistant » : PNJ de la quête du Journal — modèle custom (blouse tachée, lunettes, carnet).
 *  Il reste planté à son poste, suit les joueurs du regard, TOUSSE (il est malade — c'est le scénario),
 *  et il est invulnérable jusqu'à sa… transformation. */
public class AssistantVillager extends PathfinderMob {

    public AssistantVillager(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel sl && tickCount % 220 == 40) {
            sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.4, getZ(), 5, 0.2, 0.2, 0.2, 0.01);
            sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0, getZ(), 3, 0.2, 0.3, 0.2, 0.05);
            sl.playSound(null, blockPosition(), SoundEvents.VILLAGER_HURT, SoundSource.NEUTRAL, 0.5f, 0.65f);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND)
            NexusQuete.parler(sp, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public boolean hurt(DamageSource src, float amount) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(net.minecraft.world.entity.Entity e) { }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed(Player p) { return false; }
}
