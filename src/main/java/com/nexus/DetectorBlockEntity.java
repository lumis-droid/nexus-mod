package com.nexus;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class DetectorBlockEntity extends BlockEntity {
    public String mobId = "minecraft:zombie";
    public int count = 4;
    public int radius = 5;
    public String disguiseId = "minecraft:stone_bricks";
    private int cooldown = 0;

    public DetectorBlockEntity(BlockPos pos, BlockState state) {
        super(NexusMod.DETECTOR_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DetectorBlockEntity be) {
        if (be.cooldown > 0) { be.cooldown--; return; }
        if (!(level instanceof ServerLevel sl)) return;
        AABB area = new AABB(pos).inflate(1.0);
        List<Player> players = sl.getEntitiesOfClass(Player.class, area, p -> !p.isSpectator());
        if (players.isEmpty()) return;
        be.summon(sl, pos);
        be.cooldown = 80;
    }

    private void summon(ServerLevel sl, BlockPos pos) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(mobId)).orElse(null);
        if (type == null) return;
        RandomSource r = sl.random;
        for (int i = 0; i < count; i++) {
            BlockPos sp = findSpawn(sl, pos.offset(r.nextInt(radius * 2 + 1) - radius, 0, r.nextInt(radius * 2 + 1) - radius));
            Entity e = type.create(sl);
            if (e == null) continue;
            e.moveTo(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, r.nextFloat() * 360f, 0f);
            if (e instanceof Mob mob) mob.finalizeSpawn(sl, sl.getCurrentDifficultyAt(sp), MobSpawnType.SPAWNER, null, null);
            sl.addFreshEntity(e);
        }
        sl.levelEvent(2004, pos, 0);
        sl.playSound(null, pos, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.0f, 1.0f);
    }

    private BlockPos findSpawn(ServerLevel sl, BlockPos base) {
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos p = base.offset(0, dy, 0);
            if (sl.getBlockState(p).isAir() && sl.getBlockState(p.above()).isAir() && !sl.getBlockState(p.below()).isAir())
                return p;
        }
        return base.above();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        tag.putString("mob", mobId);
        tag.putInt("count", count);
        tag.putInt("radius", radius);
        tag.putString("disguise", disguiseId);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("mob")) mobId = tag.getString("mob");
        if (tag.contains("count")) count = tag.getInt("count");
        if (tag.contains("radius")) radius = tag.getInt("radius");
        if (tag.contains("disguise")) disguiseId = tag.getString("disguise");
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
