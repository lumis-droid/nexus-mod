package com.nexus;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** De temps en temps, un Microp qui voit un Ballon fonce dedans et le POUSSE (petit bond + cœurs). */
public class MicrobePlayGoal extends Goal {
    private static final double RANGE = 7;
    private final Microbe mob;
    private BallonEntity ball;

    public MicrobePlayGoal(Microbe mob) { this.mob = mob; this.setFlags(EnumSet.of(Goal.Flag.MOVE)); }

    @Override
    public boolean canUse() {
        int chance = mob.getTemper() == 1 ? 25 : 60;
        if (mob.getRandom().nextInt(chance) != 0) return false;
        ball = findBall();
        return ball != null;
    }

    private BallonEntity findBall() {
        List<BallonEntity> list = mob.level().getEntitiesOfClass(BallonEntity.class, mob.getBoundingBox().inflate(RANGE));
        BallonEntity best = null; double bd = Double.MAX_VALUE;
        for (BallonEntity b : list) { double d = b.distanceToSqr(mob); if (d < bd) { bd = d; best = b; } }
        return best;
    }

    @Override public void start() {
        if (ball != null) mob.getMoveControl().setWantedPosition(ball.getX(), ball.getY(), ball.getZ(), 1.4);
    }

    @Override
    public boolean canContinueToUse() {
        return ball != null && ball.isAlive() && mob.distanceToSqr(ball) > 0.4 && mob.getMoveControl().hasWanted();
    }

    @Override
    public void tick() {
        if (ball == null) return;
        mob.getLookControl().setLookAt(ball);
        if (mob.distanceToSqr(ball) < 1.3) {
            Vec3 dir = ball.position().subtract(mob.position());
            dir = new Vec3(dir.x, 0, dir.z).normalize().scale(0.42);
            ball.setDeltaMovement(ball.getDeltaMovement().add(dir.x, 0.18, dir.z));
            ball.hasImpulse = true;
            if (mob.onGround()) mob.setDeltaMovement(mob.getDeltaMovement().add(0, 0.28, 0));
            if (mob.level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + 0.4, mob.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            mob.getMoveControl().setWantedPosition(ball.getX(), ball.getY(), ball.getZ(), 1.4);
        }
    }
}
