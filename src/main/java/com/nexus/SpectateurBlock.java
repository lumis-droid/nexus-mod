package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Bloc Spectateur (jaune) : clic droit = téléportation dans la zone d'observation. */
public class SpectateurBlock extends Block {
    public SpectateurBlock(Properties p) { super(p); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) {
            if (NexusDuel.inDuelOrQueue(sp.getUUID())) { sp.displayClientMessage(Component.literal("§cTu participes au duel, tu ne peux pas devenir spectateur.").withStyle(ChatFormatting.RED), true); return InteractionResult.CONSUME; }
            NexusDuelData d = NexusDuelData.get(sp.server);
            if (d.spectator == null) { sp.displayClientMessage(Component.literal("§cAucune zone spectateur configurée."), true); return InteractionResult.CONSUME; }
            ServerLevel lvl = sp.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.tryParse(d.dim)));
            if (lvl == null) return InteractionResult.CONSUME;
            boolean dansTribune = sp.distanceToSqr(d.spectator.getX() + 0.5, d.spectator.getY(), d.spectator.getZ() + 0.5) < 49;
            if (dansTribune) {
                var sp0 = lvl.getServer().overworld().getSharedSpawnPos();
                sp.teleportTo(lvl.getServer().overworld(), sp0.getX() + 0.5, sp0.getY(), sp0.getZ() + 0.5, sp.getYRot(), sp.getXRot());
                sp.displayClientMessage(Component.literal("§7Tu quittes la tribune.").withStyle(ChatFormatting.GRAY), true);
            } else {
                sp.teleportTo(lvl, d.spectator.getX() + 0.5, d.spectator.getY(), d.spectator.getZ() + 0.5, sp.getYRot(), sp.getXRot());
                sp.displayClientMessage(Component.literal("§e👁 Tu observes le combat depuis la tribune.").withStyle(ChatFormatting.YELLOW), true);
            }
        }
        return InteractionResult.CONSUME;
    }
}
