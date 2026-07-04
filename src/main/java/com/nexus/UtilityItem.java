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

/** Pose un utilitaire d'élevage (entité) sur le bloc visé — dans l'enclos ou à côté. */
public class UtilityItem extends Item {
    private final int kind;
    private final String desc;

    public UtilityItem(int kind, String desc, Properties p) { super(p); this.kind = kind; this.desc = desc; }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level l = ctx.getLevel();
        if (!l.isClientSide) {
            BlockPos p = ctx.getClickedPos().relative(ctx.getClickedFace());
            if (l.getBlockState(p).getBlock() instanceof VivariumBlock
                    || l.getBlockState(p.below()).getBlock() instanceof VivariumBlock
                    || l.getBlockState(ctx.getClickedPos()).getBlock() instanceof VivariumBlock) {
                if (ctx.getPlayer() instanceof net.minecraft.server.level.ServerPlayer sp)
                    sp.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "§ePose-le §fÀ CÔTÉ§e de l'enclos — sa portée couvre tout l'enclos.").withStyle(net.minecraft.ChatFormatting.YELLOW), true);
                return InteractionResult.CONSUME;
            }
            UtilityEntity e = NexusMod.UTILITY_ENTITE.get().create(l);
            if (e != null) {
                e.setKind(kind);
                e.moveTo(p.getX() + 0.5, p.getY() + 0.02, p.getZ() + 0.5, 0, 0);
                l.addFreshEntity(e);
                l.playSound(null, p, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.7f, 1.3f);
                if (ctx.getPlayer() != null && !ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7" + desc).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§8Posable dans l'enclos · sneak+pince pour le déplacer.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
