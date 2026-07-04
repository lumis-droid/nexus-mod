package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class PrismaItem extends Item {
    public PrismaItem(Properties p) { super(p.rarity(Rarity.RARE)); }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.nexus.prisma").withStyle(ChatFormatting.LIGHT_PURPLE));
        t.add(Component.translatable("tooltip.nexus.prisma2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
