package com.nexus;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;

public class NexusSelection {
    public static final Map<UUID, BlockPos> reinforceCorner = new HashMap<>();
    public static final Map<UUID, BlockPos> demCorner = new HashMap<>();
    public static final Map<UUID, BlockPos> cancelCorner = new HashMap<>();
}
