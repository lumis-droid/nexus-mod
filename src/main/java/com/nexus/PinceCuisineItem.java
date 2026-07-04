package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Pince de cuisine : l'ustensile de la Table à crocs. On TAPOTE les postes de la table
 *  (planche, bol, moule) pour couper, piler et mouler — puis on porte le Moule garni au Four.
 *  Hygiène oblige : elle n'attrape PAS les Microps (c'est le rôle de la Pince classique). */
public class PinceCuisineItem extends PinceItem {
    public PinceCuisineItem(Properties p) { super(p); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7L'ustensile de la §aTable à crocs§7 :").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§8• tapote la §fplanche§8 pour couper l'herbe"));
        tooltip.add(Component.literal("§8• tapote le §fbol§8 en rythme pour piler"));
        tooltip.add(Component.literal("§8• vise le §fmoule§8 pour mouler la pâte"));
        tooltip.add(Component.literal("§8• porte le §6Moule garni§8 jusqu'au Four (maintiens le clic)"));
    }
}
