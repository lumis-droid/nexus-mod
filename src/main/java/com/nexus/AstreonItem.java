package com.nexus;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class AstreonItem extends Item {
    private static final int GOLD = 0xFFB52E;
    private static final int AMBER = 0xFFD76A;

    public AstreonItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack))
                .withStyle(s -> s.withColor(TextColor.fromRgb(GOLD)).withBold(true));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.nexus.astreon")
                .withStyle(s -> s.withColor(TextColor.fromRgb(AMBER)).withItalic(true)));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
