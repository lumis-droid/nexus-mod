package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Centime Nexus — sous-unité de la Pièce (100 centimes = 1 pièce). */
public class CentimeItem extends Item {
    public CentimeItem(Properties p) { super(p); }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.nexus.centime").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.nexus.centime2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
