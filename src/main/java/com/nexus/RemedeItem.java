package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Remède à Microps : clic droit sur un Microp malade pour le soigner. */
public class RemedeItem extends Item {
    public RemedeItem(Properties p) { super(p); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (!(entity instanceof Microbe m)) return InteractionResult.PASS;
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            if (!m.isSick()) {
                sp.displayClientMessage(Component.literal("§7Ce Microp est en pleine forme, garde ton Remède.").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            String mal = Microbe.MALADIE_NOMS[m.getMaladie()];
            m.cure();
            Objectifs.inc(sp, "soin", 1);
            if (!sp.isCreative()) stack.shrink(1);
            sp.displayClientMessage(Component.literal("§a✦ " + mal + " soigné(e) ! Il repart du bon pied.").withStyle(ChatFormatting.GREEN), true);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Soigne un Microp §2☠ malade§7 (clic droit dessus).").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§8Guérit le Rhume des spores ET la Fièvre lunaire.").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("§8Un Microp affamé ou malheureux peut tomber malade.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
