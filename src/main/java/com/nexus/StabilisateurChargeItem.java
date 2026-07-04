package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Stabilisateur chargé : reposé, il réapparaît rempli de corruption (conserve son contenu). */
public class StabilisateurChargeItem extends BlockItem {
    public StabilisateurChargeItem(Properties p) { super(NexusMod.STABILISATEUR.get(), p); }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext ctx) {
        BlockState s = super.getPlacementState(ctx);
        return s == null ? null : s.setValue(StabilisateurBlock.FILLED, true);
    }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.nexus.stabilisateur_charge").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
