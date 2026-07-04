package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.network.NetworkHooks;

/** Borne de duel : clic droit pour rejoindre/quitter la file. À 2 joueurs, le duel démarre. */
public class BorneDuelBlock extends Block {
    public BorneDuelBlock(Properties p) { super(p); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) NexusDuel.toggleQueue(sp);
        return InteractionResult.CONSUME;
    }

    /** Ouvre l'écran de sélection de kit pour ce joueur (appelé par NexusDuel). */
    public static void openKit(ServerPlayer p) {
        NexusDuel.Duel d = NexusDuel.duelOf(p.getUUID());
        if (d == null) return;
        ItemStackHandler kit = NexusDuel.kitFor(d, p.getUUID());
        NetworkHooks.openScreen(p,
                new SimpleMenuProvider((id, inv, pl) -> new DuelKitMenu(id, inv, kit),
                        Component.literal("Kit de duel — glisse tes objets puis Valide")),
                buf -> {});
    }
}
