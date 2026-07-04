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

/** Pose un Nid douillet (entité) sur le bloc visé — croisement dirigé de 2 Microps choisis. */
public class NidItem extends Item {
    public NidItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level l = ctx.getLevel();
        if (!l.isClientSide) {
            BlockPos p = ctx.getClickedPos().relative(ctx.getClickedFace());
            NidEntity n = NexusMod.NID.get().create(l);
            if (n != null) {
                n.moveTo(p.getX() + 0.5, p.getY() + 0.02, p.getZ() + 0.5, 0, 0);
                l.addFreshEntity(n);
                l.playSound(null, p, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.8f, 1.1f);
                if (ctx.getPlayer() != null && !ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Croisement dirigé : dépose 2 Microps choisis").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§7avec la §fpince§7. Clic = prédiction des gènes.").withStyle(ChatFormatting.GRAY));
    }
}
