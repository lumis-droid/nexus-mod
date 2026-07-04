package com.nexus;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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

public class CordeItem extends Item {
    public CordeItem(Properties p) { super(p); }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("tooltip.nexus.corde").withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("tooltip.nexus.corde2").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static final java.util.Map<java.util.UUID, java.util.UUID> PENDING = new java.util.HashMap<>();

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target == player) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        var server = player.getServer();
        if (server == null) return InteractionResult.PASS;
        NexusBondData data = NexusBondData.get(server);

        if (player.isShiftKeyDown() && player.hasPermissions(2)) {
            java.util.UUID first = PENDING.get(player.getUUID());
            if (first == null || first.equals(target.getUUID())) {
                PENDING.put(player.getUUID(), target.getUUID());
                player.displayClientMessage(Component.translatable("message.nexus.corde_select", target.getName()).withStyle(ChatFormatting.AQUA), true);
                return InteractionResult.CONSUME;
            }
            PENDING.remove(player.getUUID());
            if (data.isBonded(first) || data.isBonded(target.getUUID())) {
                player.displayClientMessage(Component.translatable("message.nexus.corde_busy").withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            tie(server, data, first, target.getUUID());
            net.minecraft.world.entity.Entity ea = NexusEvents.resolve(server, first);
            Component msg = Component.translatable("message.nexus.corde_tied",
                    ea != null ? ea.getName() : Component.literal("?"), target.getName()).withStyle(ChatFormatting.LIGHT_PURPLE);
            player.displayClientMessage(msg, false);
            return InteractionResult.CONSUME;
        }

        if (data.isBonded(player.getUUID()) || data.isBonded(target.getUUID())) {
            player.displayClientMessage(Component.translatable("message.nexus.corde_busy").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        tie(server, data, player.getUUID(), target.getUUID());
        if (!player.getAbilities().instabuild) stack.shrink(1);
        Component msg = Component.translatable("message.nexus.corde_tied", player.getName(), target.getName()).withStyle(ChatFormatting.LIGHT_PURPLE);
        player.displayClientMessage(msg, false);
        if (target instanceof Player other) other.displayClientMessage(msg, false);
        return InteractionResult.CONSUME;
    }

    /** Cree le lien, empeche le despawn des mobs, joue le son aux 2 bouts et synchronise les clients. */
    private static void tie(net.minecraft.server.MinecraftServer server, NexusBondData data, java.util.UUID a, java.util.UUID b) {
        data.add(a, b);
        for (java.util.UUID id : new java.util.UUID[]{a, b}) {
            net.minecraft.world.entity.Entity e = NexusEvents.resolve(server, id);
            if (e instanceof net.minecraft.world.entity.Mob mob) mob.setPersistenceRequired();
            if (e != null) e.level().playSound(null, e.blockPosition(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 1f, 1f);
        }
        NexusNetwork.syncBondsAll(server);
    }
}
