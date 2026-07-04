package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Pose l'arche du Portail vers Microps Land (entité, déplaçable à la pince, dans l'enclos). */
public class PortailItem extends Item {
    public PortailItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level l = ctx.getLevel();
        if (!l.isClientSide) {
            BlockPos p = ctx.getClickedPos().relative(ctx.getClickedFace());
            PortailEntity e = NexusMod.PORTAIL_ENTITE.get().create(l);
            if (e != null) {
                float yaw = ctx.getPlayer() != null ? ctx.getPlayer().getYRot() : 0;
                e.moveTo(p.getX() + 0.5, p.getY() + 0.02, p.getZ() + 0.5, yaw, 0);
                l.addFreshEntity(e);
                l.playSound(null, p, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
                if (ctx.getPlayer() != null && !ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Arche d'expédition vers §dMicrops Land§7.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§7Caisse pleine = départ · main vide = retours.").withStyle(ChatFormatting.GRAY));
    }
}
