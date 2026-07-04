package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class NexusRitual {
    private static final long COOLDOWN = 20L * 60 * 5;

    public static boolean trigger(ServerLevel sl, BlockPos pos, Player player) {
        NexusSavedData data = NexusSavedData.get(sl);
        long now = sl.getGameTime();
        if (data.lastRitual != Long.MIN_VALUE && now - data.lastRitual < COOLDOWN) return false;
        data.lastRitual = now;
        data.setDirty();

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(pos.above()));
            bolt.setVisualOnly(true);
            sl.addFreshEntity(bolt);
        }
        sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                90, 0.4, 0.7, 0.4, 0.06);
        sl.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                40, 0.5, 0.5, 0.5, 0.02);
        sl.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.6f, 0.6f);

        for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) {
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 0));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0));
        }
        sl.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("message.nexus.ritual", player.getDisplayName()).withStyle(ChatFormatting.GOLD),
                false);
        return true;
    }
}
