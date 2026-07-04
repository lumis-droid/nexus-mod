package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Pose une Gamelle (entité) sur le bloc visé (puis déplaçable à la pince, même dans le vivarium). */
public class GamelleItem extends Item {
    public GamelleItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level l = ctx.getLevel();
        if (!l.isClientSide) {
            BlockPos p = ctx.getClickedPos().relative(ctx.getClickedFace());
            GamelleEntity g = NexusMod.GAMELLE.get().create(l);
            if (g != null) {
                g.moveTo(p.getX() + 0.5, p.getY() + 0.02, p.getZ() + 0.5, 0, 0);
                l.addFreshEntity(g);
                l.playSound(null, p, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.7f, 1.2f);
                if (ctx.getPlayer() != null && !ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
