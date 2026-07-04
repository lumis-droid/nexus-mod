package com.nexus;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Un Microp nommé et libre (hors vivarium, non tenu) suit gentiment le joueur le plus proche. */
public class MicrobeFollowGoal extends Goal {
    private final Microbe mob;
    private Player target;

    public MicrobeFollowGoal(Microbe mob) { this.mob = mob; setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK)); }

    private boolean eligible() { return mob.hasCustomName() && !mob.isInVivarium() && !mob.isGrabbed(); }

    @Override
    public boolean canUse() {
        if (!eligible()) return false;
        Player p = mob.level().getNearestPlayer(mob, 12.0);
        if (p == null || p.isSpectator() || p.isCreative() && p.getAbilities().flying) return false;
        target = p;
        return mob.distanceToSqr(p) > 6.0;
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && target.isAlive() && eligible()
                && mob.distanceToSqr(target) > 4.0 && mob.distanceToSqr(target) < 400.0;
    }

    @Override public void stop() { target = null; }

    @Override
    public void tick() {
        if (target == null) return;
        mob.getLookControl().setLookAt(target);
        mob.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.15);
    }
}
