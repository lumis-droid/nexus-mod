package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Médaillon de renommage : clic droit sur un Microp → choisis son nom (sans enclume). */
public class MedaillonItem extends Item {
    public MedaillonItem(Properties p) { super(p); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (!(entity instanceof Microbe m)) return InteractionResult.PASS;
        if (player.level().isClientSide) {
            final int id = m.getId();
            final String actuel = m.hasCustomName() ? m.getCustomName().getString() : "";
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RenameScreen.open(id, actuel));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Clic droit sur un Microp : choisis son nom.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§8Un Microp nommé ne disparaît jamais et peut te suivre.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
