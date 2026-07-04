package com.nexus;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;

/** Le Microp va manger à la gamelle : il s'y rend CELLULE PAR CELLULE (fiable même en enclos en L),
 *  puis picore pendant 3 secondes (animation + miettes) avant d'avaler. */
public class MicrobeEatGoal extends Goal {
    private static final double RANGE = 9;
    private static final int REPAS = 60;
    private final Microbe mob;
    private GamelleEntity bowl;
    private int eatTicks;
    private int repath;

    public MicrobeEatGoal(Microbe mob) { this.mob = mob; this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK)); }

    @Override
    public boolean canUse() {
        int gate = mob.isHungry() ? 15 : (mob.getHunger() < 60 ? 120 : 240);
        if (mob.getRandom().nextInt(gate) != 0) return false;
        bowl = findBowl();
        return bowl != null;
    }

    private GamelleEntity findBowl() {
        List<GamelleEntity> list = mob.level().getEntitiesOfClass(GamelleEntity.class, mob.getBoundingBox().inflate(RANGE, 3, RANGE));
        GamelleEntity best = null; double bd = Double.MAX_VALUE;
        for (GamelleEntity g : list) { if (g.getCrocs() <= 0) continue; double d = g.distanceToSqr(mob); if (d < bd) { bd = d; best = g; } }
        return best;
    }

    @Override public void start() { eatTicks = 0; repath = 0; }

    @Override
    public void stop() {
        bowl = null; eatTicks = 0;
        mob.setEating(false);
    }

    @Override
    public boolean canContinueToUse() {
        return bowl != null && bowl.isAlive() && bowl.getCrocs() > 0 && eatTicks <= REPAS;
    }

    /** Prochain pas vers la gamelle : la cellule voisine de l'enclos qui rapproche le plus (jamais à travers un mur). */
    private void stepTowardsBowl() {
        BlockPos cell = mob.blockPosition();
        if (!(mob.level().getBlockState(cell).getBlock() instanceof VivariumBlock)
                && mob.level().getBlockState(cell.below()).getBlock() instanceof VivariumBlock) cell = cell.below();
        if (mob.isInVivarium() && mob.level().getBlockState(cell).getBlock() instanceof VivariumBlock) {
            BlockPos best = cell; double bd = cell.distToCenterSqr(bowl.getX(), bowl.getY(), bowl.getZ());
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = cell.relative(d);
                if (!(mob.level().getBlockState(n).getBlock() instanceof VivariumBlock)) continue;
                double dist = n.distToCenterSqr(bowl.getX(), bowl.getY(), bowl.getZ());
                if (dist < bd) { bd = dist; best = n; }
            }
            if (best.equals(cell))
                mob.getMoveControl().setWantedPosition(bowl.getX(), mob.getY(), bowl.getZ(), 1.1);
            else
                mob.getMoveControl().setWantedPosition(best.getX() + 0.5, mob.getY(), best.getZ() + 0.5, 1.1);
        } else {
            mob.getMoveControl().setWantedPosition(bowl.getX(), mob.getY(), bowl.getZ(), 1.1);
        }
    }

    @Override
    public void tick() {
        if (bowl == null) return;
        mob.getLookControl().setLookAt(bowl.getX(), bowl.getY(), bowl.getZ());
        double d2 = mob.distanceToSqr(bowl.getX(), mob.getY(), bowl.getZ());
        if (d2 > 1.6) {
            mob.setEating(false);
            if (--repath <= 0) { stepTowardsBowl(); repath = 10; }
            eatTicks = 0;
            return;
        }
        mob.setEating(true);
        mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0);
        eatTicks++;
        if (mob.level() instanceof ServerLevel sl) {
            if (eatTicks % 12 == 0) {
                sl.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM,
                                new net.minecraft.world.item.ItemStack(GamelleEntity.itemOf(bowl.getVariete()))),
                        bowl.getX(), bowl.getY() + 0.25, bowl.getZ(), 4, 0.12, 0.1, 0.12, 0.04);
                sl.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.35f, 1.5f + mob.getRandom().nextFloat() * 0.3f);
            }
            if (eatTicks >= REPAS && bowl.eatOne()) {
                mob.setEating(false);
                switch (bowl.getVariete()) {
                    case 1 -> { mob.addXp(2); mob.setHappiness(mob.getHappiness() + 15); }
                    case 2 -> mob.addXp(4);
                    case 3 -> {
                        mob.addXp(2);
                        if (mob.hasQueue() || mob.hasVentre()) { mob.setHappiness(mob.getHappiness() + 20); mob.setHunger(mob.getHunger() + 15); }
                    }
                    default -> mob.addXp(2);
                }
                mob.onFed();
                sl.playSound(null, mob.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.25f, 1.7f);
                eatTicks = REPAS + 1;
            }
        }
    }
}
