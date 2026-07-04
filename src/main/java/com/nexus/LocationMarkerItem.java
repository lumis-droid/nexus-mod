package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Item admin : renomme-le (enclume) avec le nom du lieu, puis clic droit sur un bloc pour enregistrer le lieu. */
public class LocationMarkerItem extends Item {
    public LocationMarkerItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        var player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("message.nexus.admin_only").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        ItemStack stack = ctx.getItemInHand();
        if (!stack.hasCustomHoverName()) {
            player.displayClientMessage(Component.translatable("message.nexus.marqueur_noname").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        String name = stack.getHoverName().getString();
        BlockPos pos = ctx.getClickedPos();
        String dim = level.dimension().location().toString();
        NexusLocationData.get(level.getServer()).set(name, dim, pos);
        player.displayClientMessage(Component.translatable("message.nexus.marqueur_set", name, pos.getX(), pos.getY(), pos.getZ())
                .withStyle(ChatFormatting.AQUA), false);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.nexus.marqueur").withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("tooltip.nexus.admin").withStyle(ChatFormatting.DARK_GRAY));
    }
}
