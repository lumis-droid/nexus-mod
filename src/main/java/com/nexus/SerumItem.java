package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Sérum de Purification : se boit (~3 s) et soigne UN cœur corrompu (vie max +2). Variante "majeur" : soigne TOUS les cœurs. */
public class SerumItem extends Item {
    private final boolean full;
    public SerumItem(Properties p) { this(p, false); }
    public SerumItem(Properties p, boolean full) { super(p); this.full = full; }

    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }
    @Override public int getUseDuration(ItemStack s) { return 60; }
    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && CorruptionData.get(player) <= 0) {
            if (player instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.literal("§7Aucun cœur corrompu à purifier.").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof Player p) {
            int c = CorruptionData.get(p);
            if (c > 0) {
                int healed = full ? c : 1;
                CorruptionData.set(p, full ? 0 : c - 1);
                CorruptionData.applyMaxHealth(p);
                if (p instanceof ServerPlayer sp) {
                    NexusNetwork.syncCorruptionToPlayer(sp);
                    ServerLevel sl = sp.serverLevel();
                    int n = full ? 90 : 40;
                    sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), n, 0.5, 0.8, 0.5, 0.07);
                    sl.sendParticles(ParticleTypes.HEART, sp.getX(), sp.getY() + 1.2, sp.getZ(), full ? 12 : 5, 0.4, 0.4, 0.4, 0.02);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, full ? 1.2f : 1.5f);
                    sp.displayClientMessage(Component.literal(full
                            ? "§b✦ Purification totale : " + healed + " cœurs restaurés !"
                            : "§b✦ Un cœur est purifié. Cœurs corrompus restants : " + (c - 1)).withStyle(ChatFormatting.AQUA), true);
                }
            }
        }
        return ItemUtils.createFilledResult(stack, entity instanceof Player p2 ? p2 : null, new ItemStack(Items.GLASS_BOTTLE));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(full ? "tooltip.nexus.serum_majeur" : "tooltip.nexus.serum_purification").withStyle(ChatFormatting.AQUA));
    }
}
