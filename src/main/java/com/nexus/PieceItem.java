package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Pièce Nexus — la monnaie du serveur. */
public class PieceItem extends Item {
    public PieceItem(Properties p) { super(p); }

    @Override public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.nexus.piece").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.nexus.piece2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
