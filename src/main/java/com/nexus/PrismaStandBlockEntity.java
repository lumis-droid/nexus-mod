package com.nexus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

public class PrismaStandBlockEntity extends BlockEntity {
    private ItemStack prisma = ItemStack.EMPTY;
    public float clientAnim;
    private String targetKey;
    private final Map<String, Integer> needed = new LinkedHashMap<>();
    private int ticks;

    public PrismaStandBlockEntity(BlockPos p, BlockState s) { super(NexusMod.PRISMA_STAND_BE.get(), p, s); }

    public ItemStack getPrisma() { return prisma; }
    public void setPrisma(ItemStack s) { prisma = s; resetRitual(); setChanged(); syncToClient(); }
    private void resetRitual() { targetKey = null; needed.clear(); }
    /** Consomme le prisma sans annuler le rituel en cours (il reste actif jusqu'a la boussole). */
    private void consumePrisma() { prisma = ItemStack.EMPTY; setChanged(); syncToClient(); }

    private void syncToClient() {
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static void serverTick(Level lvl, BlockPos pos, BlockState st, PrismaStandBlockEntity be) {
        if (!(lvl instanceof ServerLevel sl)) return;
        if (++be.ticks % 10 != 0) return;
        if (be.prisma.isEmpty() && be.targetKey == null) return;

        BlockPos cauldron = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = pos.relative(d);
            BlockState cs = sl.getBlockState(p);
            if (cs.is(Blocks.WATER_CAULDRON) && cs.getValue(LayeredCauldronBlock.LEVEL) >= 1) { cauldron = p; break; }
        }
        if (cauldron == null) { if (be.targetKey != null) be.resetRitual(); return; }

        AABB box = new AABB(cauldron).inflate(0.15, 0.5, 0.15);
        List<ItemEntity> items = sl.getEntitiesOfClass(ItemEntity.class, box, ItemEntity::isAlive);

        if (be.targetKey == null) {
            for (ItemEntity ie : items) {
                ItemStack s = ie.getItem();
                if (s.is(Items.PAPER) && s.hasCustomHoverName()) {
                    String name = s.getHoverName().getString();
                    NexusLocationData.Loc loc = NexusLocationData.get(sl.getServer()).get(name);
                    if (loc != null) {
                        s.shrink(1); if (s.isEmpty()) ie.discard(); else ie.setItem(s);
                        be.targetKey = name.toLowerCase(Locale.ROOT);
                        be.needed.clear();
                        be.needed.putAll(NexusConfig.prismaIngredients());
                        be.consumePrisma();
                        ItemStack grimoire = makeRecipeBook(loc.name, be.needed);
                        ItemEntity bd = new ItemEntity(sl, cauldron.getX() + 0.5, cauldron.getY() + 1.1, cauldron.getZ() + 0.5, grimoire);
                        bd.setDeltaMovement(0, 0.2, 0);
                        sl.addFreshEntity(bd);
                        be.setChanged();
                        for (ServerPlayer pl : nearby(sl, pos))
                            pl.displayClientMessage(Component.translatable("message.nexus.prisma_awaken", loc.name).withStyle(ChatFormatting.LIGHT_PURPLE), false);
                        effect(sl, cauldron, false);
                    }
                    break;
                }
            }
        } else {
            NexusLocationData.Loc loc = NexusLocationData.get(sl.getServer()).get(be.targetKey);
            if (loc == null) { be.resetRitual(); return; }
            boolean changed = false;
            for (ItemEntity ie : items) {
                ItemStack s = ie.getItem();
                if (s.isEmpty()) continue;
                var key = ForgeRegistries.ITEMS.getKey(s.getItem());
                if (key == null) continue;
                Integer rem = be.needed.get(key.toString());
                if (rem != null && rem > 0) {
                    int take = Math.min(rem, s.getCount());
                    be.needed.put(key.toString(), rem - take);
                    s.shrink(take); if (s.isEmpty()) ie.discard(); else ie.setItem(s);
                    changed = true;
                }
            }
            if (changed) { be.setChanged(); effect(sl, cauldron, false); }
            boolean done = be.needed.values().stream().allMatch(v -> v <= 0);
            if (done) {
                ItemStack compass = makeCompass(loc);
                ItemEntity drop = new ItemEntity(sl, cauldron.getX() + 0.5, cauldron.getY() + 1.1, cauldron.getZ() + 0.5, compass);
                drop.setDeltaMovement(0, 0.2, 0);
                sl.addFreshEntity(drop);
                effect(sl, cauldron, true);
                sl.playSound(null, cauldron, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8f, 1.3f);
                for (ServerPlayer pl : nearby(sl, pos))
                    pl.displayClientMessage(Component.translatable("message.nexus.prisma_found", loc.name).withStyle(ChatFormatting.AQUA), false);
                be.resetRitual(); be.setChanged();
            }
        }
    }

    private static List<ServerPlayer> nearby(ServerLevel sl, BlockPos pos) {
        AABB a = new AABB(pos).inflate(16);
        return sl.getEntitiesOfClass(ServerPlayer.class, a, p -> true);
    }

    /** Cree un grimoire (livre ecrit) listant les ingredients a jeter dans le chaudron. */
    private static ItemStack makeRecipeBook(String locName, Map<String, Integer> needed) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "Rituel du Prisma");
        tag.putString("author", "Le Prisma");
        StringBuilder sb = new StringBuilder();
        sb.append("Pour localiser :\n").append(locName).append("\n\nJette dans le chaudron :\n");
        for (Map.Entry<String, Integer> e : needed.entrySet()) {
            var item = ForgeRegistries.ITEMS.getValue(net.minecraft.resources.ResourceLocation.tryParse(e.getKey()));
            String disp = item != null ? new ItemStack(item).getHoverName().getString() : e.getKey();
            sb.append("\n- ").append(e.getValue()).append("x ").append(disp);
        }
        sb.append("\n\nPuis recupere ta boussole au-dessus du chaudron.");
        ListTag pages = new ListTag();
        pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(sb.toString()))));
        tag.put("pages", pages);
        return book;
    }

    private static void effect(ServerLevel sl, BlockPos cauldron, boolean success) {
        double x = cauldron.getX() + 0.5, y = cauldron.getY() + 0.9, z = cauldron.getZ() + 0.5;
        sl.sendParticles(success ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.WITCH, x, y, z, success ? 30 : 8, 0.3, 0.3, 0.3, success ? 0.2 : 0.0);
        sl.sendParticles(ParticleTypes.END_ROD, x, y, z, 6, 0.2, 0.2, 0.2, 0.02);
        if (!success) sl.playSound(null, cauldron, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6f, 1.6f);
    }

    private static ItemStack makeCompass(NexusLocationData.Loc loc) {
        ItemStack c = new ItemStack(Items.COMPASS);
        CompoundTag tag = c.getOrCreateTag();
        tag.putBoolean("LodestoneTracked", false);
        tag.putString("LodestoneDimension", loc.dim);
        CompoundTag p = new CompoundTag();
        p.putInt("X", loc.pos.getX()); p.putInt("Y", loc.pos.getY()); p.putInt("Z", loc.pos.getZ());
        tag.put("LodestonePos", p);
        c.setHoverName(Component.translatable("item.nexus.boussole_lieu", loc.name).withStyle(ChatFormatting.AQUA));
        return c;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!prisma.isEmpty()) tag.put("prisma", prisma.save(new CompoundTag()));
        if (targetKey != null) tag.putString("target", targetKey);
        ListTag need = new ListTag();
        for (Map.Entry<String, Integer> e : needed.entrySet()) {
            CompoundTag c = new CompoundTag(); c.putString("id", e.getKey()); c.putInt("n", e.getValue()); need.add(c);
        }
        tag.put("needed", need);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        prisma = tag.contains("prisma") ? ItemStack.of(tag.getCompound("prisma")) : ItemStack.EMPTY;
        targetKey = tag.contains("target") ? tag.getString("target") : null;
        needed.clear();
        ListTag need = tag.getList("needed", Tag.TAG_COMPOUND);
        for (int i = 0; i < need.size(); i++) { CompoundTag c = need.getCompound(i); needed.put(c.getString("id"), c.getInt("n")); }
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag t = new CompoundTag();
        if (!prisma.isEmpty()) t.put("prisma", prisma.save(new CompoundTag()));
        return t;
    }
    @Override public void handleUpdateTag(CompoundTag tag) {
        prisma = tag.contains("prisma") ? ItemStack.of(tag.getCompound("prisma")) : ItemStack.EMPTY;
    }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
