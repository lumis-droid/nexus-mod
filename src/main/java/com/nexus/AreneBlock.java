package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Bloc Arène : marqueur central. Clic droit = rappel du fonctionnement. */
public class AreneBlock extends Block {
    public AreneBlock(Properties p) { super(p); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (NexusDuel.inDuelOrQueue(sp.getUUID())) { sp.displayClientMessage(Component.literal("§eTu es déjà engagé dans un duel."), true); return InteractionResult.CONSUME; }
        NexusDuelData d = NexusDuelData.get(sp.server);
        if (d.center == null) { sp.displayClientMessage(Component.literal("§cArène non configurée (/duel arena)."), true); return InteractionResult.CONSUME; }
        var lvl = sp.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.tryParse(d.dim)));
        if (lvl == null) return InteractionResult.CONSUME;
        double distSqr = sp.distanceToSqr(d.center.getX() + 0.5, sp.getY(), d.center.getZ() + 0.5);
        double rng = d.radius + 4;
        if (sp.level() != lvl || distSqr > rng * rng) {
            int items = NexusDuel.countItems(sp);
            if (items > NexusDuel.MAX_ITEMS) {
                sp.displayClientMessage(Component.literal("§c⚠ Tu portes §f" + items + "§c objets. Pour entrer dans l'arène : §f" + NexusDuel.MAX_ITEMS + " objets max§c sur toi (range le reste dans un coffre, et pas de sacs).").withStyle(net.minecraft.ChatFormatting.RED), false);
                return InteractionResult.CONSUME;
            }
            sp.teleportTo(lvl, d.center.getX() + 0.5, d.center.getY(), d.center.getZ() + 0.5, sp.getYRot(), 0);
            sp.displayClientMessage(Component.literal("§6⚔ Tu entres dans l'arène ! (§e" + NexusDuel.MAX_ITEMS + " objets max§6) Monte sur un bloc §cPrêt§6 (→ §avert§6). À 2, le duel démarre.").withStyle(net.minecraft.ChatFormatting.GOLD), false);
        } else {
            sp.displayClientMessage(Component.literal("§6⚔ Place-toi sur un bloc §cPrêt§6 (→ §avert§6). §e" + NexusDuel.MAX_ITEMS + " objets max§6, pas de sacs (range le reste dans un coffre)."), false);
        }
        return InteractionResult.CONSUME;
    }
}
