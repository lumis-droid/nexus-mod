package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Kit de sol : clic droit sur un bloc d'enclos → change son sol (effet de gameplay). Sneak = retire (Prairie). */
public class KitSolItem extends Item {
    final int floor;
    private final String effet;

    public KitSolItem(int floor, String effet, Properties p) { super(p); this.floor = floor; this.effet = effet; }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level l = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState st = l.getBlockState(pos);
        if (!(st.getBlock() instanceof VivariumBlock)) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.SUCCESS;

        boolean retirer = ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown();
        int cible = retirer ? VivariumBlock.SOL_PRAIRIE : floor;
        if (st.getValue(VivariumBlock.SOL) == cible) {
            if (ctx.getPlayer() instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.literal("§7Ce bloc a déjà ce sol (" + VivariumBlock.SOL_NOMS[cible] + ").").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        l.setBlock(pos, st.setValue(VivariumBlock.SOL, cible), 3);
        l.playSound(null, pos, cible == VivariumBlock.SOL_BASSIN ? SoundEvents.BUCKET_EMPTY : SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.8f, 1.1f);
        if (!retirer && ctx.getPlayer() != null && !ctx.getPlayer().isCreative()) ctx.getItemInHand().shrink(1);
        if (ctx.getPlayer() instanceof ServerPlayer sp)
            sp.displayClientMessage(Component.literal(retirer
                    ? "§7Sol retiré : retour à la §fPrairie§7."
                    : "§a✦ Sol posé : §f" + VivariumBlock.SOL_NOMS[cible] + "§a.").withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Sol d'enclos : §f" + VivariumBlock.SOL_NOMS[floor]).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§d" + effet));
        tooltip.add(Component.literal("§8Clic droit sur un bloc d'enclos · sneak = retirer.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
