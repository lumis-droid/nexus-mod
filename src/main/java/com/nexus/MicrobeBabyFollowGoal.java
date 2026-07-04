package com.nexus;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;

/** Un bébé Microp suit l'adulte le plus proche (dans son vivarium ou à côté). */
public class MicrobeBabyFollowGoal extends Goal {
    private final Microbe mob;
    private Microbe adult;

    public MicrobeBabyFollowGoal(Microbe mob) { this.mob = mob; setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK)); }

    @Override
    public boolean canUse() {
        if (!mob.isBaby() || mob.isGrabbed()) return false;
        adult = findAdult();
        return adult != null && mob.distanceToSqr(adult) > 4.0;
    }

    private Microbe findAdult() {
        Microbe best = null; double bd = Double.MAX_VALUE;
        for (Microbe o : mob.level().getEntitiesOfClass(Microbe.class, mob.getBoundingBox().inflate(8.0))) {
            if (o == mob || o.isBaby()) continue;
            double d = mob.distanceToSqr(o);
            if (d < bd) { bd = d; best = o; }
        }
        return best;
    }

    @Override
    public boolean canContinueToUse() {
        return mob.isBaby() && adult != null && adult.isAlive() && !adult.isBaby()
                && !mob.isGrabbed() && mob.distanceToSqr(adult) > 2.5 && mob.distanceToSqr(adult) < 256.0;
    }

    @Override public void stop() { adult = null; }

    @Override
    public void tick() {
        if (adult == null) return;
        mob.getLookControl().setLookAt(adult);
        mob.getMoveControl().setWantedPosition(adult.getX(), adult.getY(), adult.getZ(), 1.1);
    }
}
