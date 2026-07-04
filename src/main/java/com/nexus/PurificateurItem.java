package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Purificateur : clic droit sur la corruption pour la nettoyer (stoppe les sources + efface les blocs corrompus autour). */
public class PurificateurItem extends Item {
    private static final int RADIUS = 8;

    public PurificateurItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        BlockPos c = ctx.getClickedPos();
        NexusSavedData data = NexusSavedData.get(sl);
        var AIR = Blocks.AIR.defaultBlockState();
        int cleaned = 0;

        for (int x = -RADIUS; x <= RADIUS; x++) for (int y = -RADIUS; y <= RADIUS; y++) for (int z = -RADIUS; z <= RADIUS; z++) {
            BlockPos p = c.offset(x, y, z);
            if (sl.getBlockState(p).is(NexusMod.CORRUPTION.get())) {
                sl.setBlock(p, AIR, 3);
                data.corruptionSources.remove(p.asLong());
                cleaned++;
            }
        }
        for (Long key : new ArrayList<>(data.corrupted.keySet())) {
            BlockPos p = BlockPos.of(key);
            if (Math.abs(p.getX() - c.getX()) <= RADIUS && Math.abs(p.getY() - c.getY()) <= RADIUS && Math.abs(p.getZ() - c.getZ()) <= RADIUS) {
                sl.setBlock(p, originalState(data.corrupted.remove(key)), 3);
                cleaned++;
            }
        }
        data.setDirty();

        sl.sendParticles(ParticleTypes.END_ROD, c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 40, RADIUS * 0.4, RADIUS * 0.4, RADIUS * 0.4, 0.05);
        sl.playSound(null, c, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1f, 1.6f);
        if (ctx.getPlayer() != null) {
            ctx.getPlayer().displayClientMessage(Component.literal("§b✦ Purification : " + cleaned + " blocs nettoyés.").withStyle(ChatFormatting.AQUA), true);
            ctx.getItemInHand().hurtAndBreak(1, ctx.getPlayer(), pl -> pl.broadcastBreakEvent(ctx.getHand()));
        }
        return InteractionResult.CONSUME;
    }

    /** Reconvertit l'id de bloc stocké en BlockState (air si inconnu). */
    static net.minecraft.world.level.block.state.BlockState originalState(String id) {
        if (id == null) return Blocks.AIR.defaultBlockState();
        var rl = net.minecraft.resources.ResourceLocation.tryParse(id);
        var b = rl == null ? null : net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(rl);
        return b == null ? Blocks.AIR.defaultBlockState() : b.defaultBlockState();
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.nexus.purificateur").withStyle(ChatFormatting.AQUA));
    }
}
