package com.nexus;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;

/** Balade dans le vivarium via MoveControl (fonctionne même dans un petit espace, sans pathfinding).
 *  Fréquente, et couvre TOUT l'habitat relié (plusieurs enclos collés = ils vont partout). */
public class MicrobeStrollGoal extends Goal {
    private final Microbe mob;
    private double tx, ty, tz;

    public MicrobeStrollGoal(Microbe mob) { this.mob = mob; this.setFlags(EnumSet.of(Goal.Flag.MOVE)); }

    @Override
    public boolean canUse() {
        if (!mob.hasRestriction()) return false;
        if (!mob.level().isDay()) return false;
        if (mob.getRandom().nextInt(10) != 0) return false;
        double[] t = mob.roamTarget(mob.getRandom());
        tx = t[0]; ty = t[1]; tz = t[2];
        return true;
    }

    @Override public void start() { mob.getMoveControl().setWantedPosition(tx, ty, tz, 0.85); }

    @Override
    public boolean canContinueToUse() {
        return mob.getMoveControl().hasWanted() && mob.distanceToSqr(tx, ty, tz) > 0.45;
    }
}
