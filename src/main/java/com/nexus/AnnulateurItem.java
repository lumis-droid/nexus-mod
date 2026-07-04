package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class AnnulateurItem extends Item {
    public AnnulateurItem(Properties p) { super(p); }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return NexusTools.use(ctx, NexusTools.Mode.CANCEL);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && level instanceof ServerLevel sl && player.isShiftKeyDown()) {
            if (!player.hasPermissions(2)) {
                player.displayClientMessage(Component.translatable("message.nexus.admin_only").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            NexusSavedData data = NexusSavedData.get(sl);
            int n = data.reinforced.size() + data.noDrop.size();
            data.reinforced.clear();
            data.noDrop.clear();
            data.setDirty();
            NexusNetwork.syncDimension(sl);
            player.displayClientMessage(Component.translatable("message.nexus.cancel_all", n).withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.nexus.annulateur").withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("tooltip.nexus.annulateur_zone").withStyle(ChatFormatting.DARK_GRAY));
        t.add(Component.translatable("tooltip.nexus.annulateur_all").withStyle(ChatFormatting.DARK_GRAY));
        t.add(Component.translatable("tooltip.nexus.admin").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
    }
}
