package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Page de lore (quête du Journal) : brillance + lignes de tooltip traduites. */
public class PageItem extends Item {
    private final boolean foil;
    private final String[] tooltipKeys;

    public PageItem(Properties props, boolean foil, String... tooltipKeys) {
        super(props);
        this.foil = foil;
        this.tooltipKeys = tooltipKeys;
    }

    @Override public boolean isFoil(ItemStack s) { return foil; }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        for (String key : tooltipKeys)
            t.add(Component.translatable(key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
