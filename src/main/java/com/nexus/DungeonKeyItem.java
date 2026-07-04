package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class DungeonKeyItem extends Item {
    public DungeonKeyItem(Properties p) { super(p); }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (level.isClientSide || !(level instanceof ServerLevel sl) || player == null)
            return InteractionResult.SUCCESS;
        if (!player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("message.nexus.admin_only").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        int rooms = DungeonGenerator.generate(sl, ctx.getClickedPos(), sl.getRandom());
        player.displayClientMessage(Component.translatable("message.nexus.dungeon", rooms).withStyle(ChatFormatting.GOLD), false);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.nexus.cle_donjon").withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("tooltip.nexus.admin").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
    }
}
