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

/** Vitamine lunaire : préventif au Nectar — protège un Microp des maladies pendant 1 jour. */
public class VitamineItem extends Item {
    public static final int DUREE = 24000;

    public VitamineItem(Properties p) { super(p); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (!(entity instanceof Microbe m)) return InteractionResult.PASS;
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            if (m.isSick()) {
                sp.displayClientMessage(Component.literal("§eTrop tard, il est déjà §2☠ malade§e : il lui faut un §fRemède§e.").withStyle(ChatFormatting.YELLOW), true);
                return InteractionResult.CONSUME;
            }
            if (m.hasCarapace()) {
                sp.displayClientMessage(Component.literal("§7Sa carapace l'immunise déjà — garde ta Vitamine.").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            if (m.isVitamine()) {
                sp.displayClientMessage(Component.literal("§7Déjà vitaminé (encore ~" + (m.getVita() / 1200 + 1) + " min).").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            m.setVita(DUREE);
            if (!sp.isCreative()) stack.shrink(1);
            if (sp.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, m.getX(), m.getY() + 0.4, m.getZ(), 8, 0.2, 0.25, 0.2, 0.02);
                sl.playSound(null, m.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.NEUTRAL, 0.6f, 1.7f);
            }
            sp.displayClientMessage(Component.literal("§a✦ Vitamine lunaire administrée : protégé des maladies pendant 1 jour.").withStyle(ChatFormatting.GREEN), true);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Préventif : protège un Microp des §2maladies§7 pendant §f1 jour§7.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§8Distillée à partir de Nectar lunaire de Luciole.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
