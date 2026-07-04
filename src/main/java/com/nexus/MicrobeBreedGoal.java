package com.nexus;

import java.util.EnumSet;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

/** Parade nuptiale : deux Microps adultes « amoureux » se rejoignent dans le vivarium (cœurs),
 *  puis l'un d'eux pond un œuf au point de rencontre. */
public class MicrobeBreedGoal extends Goal {
    private final Microbe mob;
    private Microbe partner;
    private int meetTime;

    public MicrobeBreedGoal(Microbe mob) { this.mob = mob; setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK)); }

    @Override
    public boolean canUse() {
        if (!mob.isReadyToBreed()) return false;
        partner = findPartner();
        return partner != null;
    }

    private Microbe findPartner() {
        Microbe best = null; double bd = Double.MAX_VALUE;
        for (Microbe o : mob.level().getEntitiesOfClass(Microbe.class, mob.getBoundingBox().inflate(7.0))) {
            if (o == mob || !o.isReadyToBreed()) continue;
            double d = mob.distanceToSqr(o);
            if (d < bd) { bd = d; best = o; }
        }
        return best;
    }

    @Override
    public boolean canContinueToUse() {
        return partner != null && partner.isAlive() && partner.isReadyToBreed() && mob.isReadyToBreed();
    }

    @Override public void start() { meetTime = 0; }
    @Override public void stop() { partner = null; meetTime = 0; }

    @Override
    public void tick() {
        if (partner == null) return;
        mob.getLookControl().setLookAt(partner);
        double d2 = mob.distanceToSqr(partner);
        if (d2 > 2.2) {
            mob.getMoveControl().setWantedPosition(partner.getX(), partner.getY(), partner.getZ(), 1.0);
            meetTime = 0;
        } else {
            meetTime++;
            if (mob.level() instanceof ServerLevel sl && mob.tickCount % 8 == 0)
                sl.sendParticles(ParticleTypes.HEART, (mob.getX() + partner.getX()) / 2, mob.getY() + 0.5, (mob.getZ() + partner.getZ()) / 2, 1, 0.2, 0.2, 0.2, 0.0);
            if (meetTime >= 40 && mob.getId() < partner.getId()) {
                mob.breed(partner);
                meetTime = 0;
            }
        }
    }
}
