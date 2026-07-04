package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Pose un Ballon (entité physique) sur le bloc visé. */
public class BallonItem extends Item {
    public BallonItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level l = ctx.getLevel();
        if (!l.isClientSide) {
            BlockPos p = ctx.getClickedPos().relative(ctx.getClickedFace());
            BallonEntity b = NexusMod.BALLON_ENTITY.get().create(l);
            if (b != null) {
                b.moveTo(p.getX() + 0.5, p.getY() + 0.05, p.getZ() + 0.5, l.random.nextFloat() * 360f, 0);
                l.addFreshEntity(b);
                l.playSound(null, p, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7f, 1.4f);
                if (ctx.getPlayer() != null && !ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
