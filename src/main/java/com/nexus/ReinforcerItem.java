package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class ReinforcerItem extends Item {
    public ReinforcerItem(Properties p) { super(p); }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return NexusTools.use(ctx, NexusTools.Mode.REINFORCE);
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.nexus.renforceur").withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("tooltip.nexus.zone").withStyle(ChatFormatting.DARK_GRAY));
        t.add(Component.translatable("tooltip.nexus.admin").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
    }
}
