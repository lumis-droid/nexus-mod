package com.nexus;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class ArtifactItem extends Item {
    public final float r, g, b;
    private final String tooltipKey;

    public ArtifactItem(float r, float g, float b, String tooltipKey) {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
        this.r = r; this.g = g; this.b = b; this.tooltipKey = tooltipKey;
    }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        t.add(Component.translatable("tooltip.nexus.artefact").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
