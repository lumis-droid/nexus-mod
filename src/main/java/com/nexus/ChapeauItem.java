package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Chapeau de Microp : clic droit sur un Microp pour l'équiper (l'ancien chapeau est rendu).
 *  Re-clic avec le MÊME chapeau : on le retire. */
public class ChapeauItem extends Item {
    final int kind;

    public ChapeauItem(int kind, Properties p) { super(p); this.kind = kind; }

    static ItemStack itemOf(int kind) {
        return switch (kind) {
            case ChapeauxModel.COURONNE -> new ItemStack(NexusMod.CHAPEAU_COURONNE.get());
            case ChapeauxModel.NOEUD -> new ItemStack(NexusMod.CHAPEAU_NOEUD.get());
            case ChapeauxModel.BERET -> new ItemStack(NexusMod.CHAPEAU_BERET.get());
            case ChapeauxModel.LUNETTES -> new ItemStack(NexusMod.CHAPEAU_LUNETTES.get());
            case ChapeauxModel.HAUT_DE_FORME -> new ItemStack(NexusMod.CHAPEAU_HAUT.get());
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (!(entity instanceof Microbe m)) return InteractionResult.PASS;
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            if (m.getHat() == kind) {
                m.setHat(0);
                ItemStack back = itemOf(kind);
                if (!sp.getInventory().add(back)) sp.drop(back, false);
                sp.displayClientMessage(Component.literal("§7Chapeau retiré."), true);
                return InteractionResult.CONSUME;
            }
            if (m.getHat() != 0) {
                ItemStack old = itemOf(m.getHat());
                if (!old.isEmpty() && !sp.getInventory().add(old)) sp.drop(old, false);
            }
            m.setHat(kind);
            if (!sp.isCreative()) stack.shrink(1);
            sp.level().playSound(null, m.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.NEUTRAL, 0.7f, 1.4f);
            sp.displayClientMessage(Component.literal("§a✦ Chapeau équipé — quel style !"), true);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Clic droit sur un Microp pour l'équiper.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§8Re-clic avec le même chapeau : le retirer.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
