package com.nexus;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class NexusTools {
    private static final long MAX_VOLUME = 32768;

    public enum Mode { REINFORCE, DEMAT, CANCEL }

    public static InteractionResult use(UseOnContext ctx, Mode mode) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (level.isClientSide || !(level instanceof ServerLevel sl) || player == null)
            return InteractionResult.SUCCESS;
        if (!player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("message.nexus.admin_only").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        NexusSavedData data = NexusSavedData.get(sl);
        BlockPos pos = ctx.getClickedPos();
        UUID id = player.getUUID();

        if (mode == Mode.CANCEL) {
            ChatFormatting col = ChatFormatting.AQUA;
            Map<UUID, BlockPos> corners = NexusSelection.cancelCorner;
            if (player.isShiftKeyDown()) {
                BlockPos first = corners.remove(id);
                if (first == null) {
                    corners.put(id, pos);
                    player.displayClientMessage(Component.translatable("message.nexus.corner1").withStyle(col), true);
                } else {
                    int n = clearBox(data, first, pos);
                    if (n < 0) {
                        player.displayClientMessage(Component.translatable("message.nexus.zone_toobig").withStyle(ChatFormatting.RED), true);
                    } else {
                        data.setDirty(); NexusNetwork.syncDimension(sl);
                        player.displayClientMessage(Component.translatable("message.nexus.zone_cleared", n).withStyle(col), true);
                    }
                }
                return InteractionResult.SUCCESS;
            }
            long key = pos.asLong();
            boolean removed = data.reinforced.remove(key) | data.noDrop.remove(key);
            if (removed) {
                data.setDirty(); NexusNetwork.syncDimension(sl);
                player.displayClientMessage(Component.translatable("message.nexus.cancel_done").withStyle(col), true);
            } else {
                player.displayClientMessage(Component.translatable("message.nexus.cancel_none").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResult.SUCCESS;
        }

        boolean reinforce = mode == Mode.REINFORCE;
        ChatFormatting col = reinforce ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE;
        Set<Long> set = reinforce ? data.reinforced : data.noDrop;
        Map<UUID, BlockPos> corners = reinforce ? NexusSelection.reinforceCorner : NexusSelection.demCorner;

        if (player.isShiftKeyDown()) {
            BlockPos first = corners.remove(id);
            if (first == null) {
                corners.put(id, pos);
                player.displayClientMessage(Component.translatable("message.nexus.corner1").withStyle(col), true);
            } else {
                int n = fillBox(sl, set, first, pos);
                if (n < 0) {
                    player.displayClientMessage(Component.translatable("message.nexus.zone_toobig").withStyle(ChatFormatting.RED), true);
                } else {
                    data.setDirty(); NexusNetwork.syncDimension(sl);
                    player.displayClientMessage(Component.translatable("message.nexus.zone_done", n).withStyle(col), true);
                }
            }
            return InteractionResult.SUCCESS;
        }

        long key = pos.asLong();
        if (set.contains(key)) {
            set.remove(key);
            String msg = reinforce ? "message.nexus.reinforced_off" : "message.nexus.demat_off";
            player.displayClientMessage(Component.translatable(msg).withStyle(col), true);
        } else {
            if (sl.getBlockState(pos).isAir()) {
                player.displayClientMessage(Component.translatable("message.nexus.no_air").withStyle(ChatFormatting.RED), true);
                return InteractionResult.SUCCESS;
            }
            set.add(key);
            String msg = reinforce ? "message.nexus.reinforced_on" : "message.nexus.demat_on";
            player.displayClientMessage(Component.translatable(msg).withStyle(col), true);
        }
        data.setDirty(); NexusNetwork.syncDimension(sl);
        return InteractionResult.SUCCESS;
    }

    private static int fillBox(ServerLevel sl, Set<Long> set, BlockPos a, BlockPos b) {
        int x0 = Math.min(a.getX(), b.getX()), x1 = Math.max(a.getX(), b.getX());
        int y0 = Math.min(a.getY(), b.getY()), y1 = Math.max(a.getY(), b.getY());
        int z0 = Math.min(a.getZ(), b.getZ()), z1 = Math.max(a.getZ(), b.getZ());
        long vol = (long) (x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1);
        if (vol > MAX_VOLUME) return -1;
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++) {
                    m.set(x, y, z);
                    if (sl.getBlockState(m).isAir()) continue;
                    if (set.add(BlockPos.asLong(x, y, z))) n++;
                }
        return n;
    }

    private static int clearBox(NexusSavedData data, BlockPos a, BlockPos b) {
        int x0 = Math.min(a.getX(), b.getX()), x1 = Math.max(a.getX(), b.getX());
        int y0 = Math.min(a.getY(), b.getY()), y1 = Math.max(a.getY(), b.getY());
        int z0 = Math.min(a.getZ(), b.getZ()), z1 = Math.max(a.getZ(), b.getZ());
        long vol = (long) (x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1);
        if (vol > MAX_VOLUME) return -1;
        int n = 0;
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++) {
                    long key = BlockPos.asLong(x, y, z);
                    if (data.reinforced.remove(key) | data.noDrop.remove(key)) n++;
                }
        return n;
    }
}
