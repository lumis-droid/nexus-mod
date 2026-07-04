package com.nexus;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix4f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = NexusMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientRenderHandler {
    private static final double MAX = 96 * 96;
    private static final Set<Long> detectorCache = new HashSet<>();
    private static int frame = 0;

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        renderBonds(mc, event);

        Item main = mc.player.getMainHandItem().getItem();
        Item off = mc.player.getOffhandItem().getItem();
        boolean showR = main == NexusMod.RENFORCEUR.get() || off == NexusMod.RENFORCEUR.get();
        boolean showD = main == NexusMod.DEMATERIALISATEUR.get() || off == NexusMod.DEMATERIALISATEUR.get();
        boolean showDet = main == NexusMod.DETECTEUR_ITEM.get() || off == NexusMod.DETECTEUR_ITEM.get();
        if (!showR && !showD && !showDet) return;

        if (showDet) scanDetectors(mc);

        PoseStack pose = event.getPoseStack();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        if (showR) draw(NexusClientData.reinforced, pose, vc, cam, 1.0f, 0.78f, 0.18f);
        if (showD) draw(NexusClientData.noDrop, pose, vc, cam, 0.80f, 0.35f, 0.98f);
        if (showDet) draw(detectorCache, pose, vc, cam, 1.0f, 0.20f, 0.20f);
        pose.popPose();
        buf.endBatch(RenderType.lines());
    }

    private static void scanDetectors(Minecraft mc) {
        if (frame++ % 20 != 0) return;
        detectorCache.clear();
        BlockPos c = mc.player.blockPosition();
        int R = 12;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -R; dx <= R; dx++) for (int dy = -R; dy <= R; dy++) for (int dz = -R; dz <= R; dz++) {
            m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
            if (mc.level.getBlockState(m).getBlock() == NexusMod.DETECTEUR.get())
                detectorCache.add(m.asLong());
        }
    }

    private static void draw(Set<Long> set, PoseStack pose, VertexConsumer vc, Vec3 cam, float r, float g, float b) {
        for (long key : set) {
            BlockPos p = BlockPos.of(key);
            double dx = p.getX() + 0.5 - cam.x, dy = p.getY() + 0.5 - cam.y, dz = p.getZ() + 0.5 - cam.z;
            if (dx * dx + dy * dy + dz * dz > MAX) continue;
            LevelRenderer.renderLineBox(pose, vc, new AABB(p).inflate(0.002), r, g, b, 1.0f);
        }
    }


    private static void renderBonds(Minecraft mc, RenderLevelStageEvent event) {
        if (NexusClientData.bonds.isEmpty()) return;
        ClientLevel level = mc.level;
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        float partial = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        for (UUID[] pair : NexusClientData.bonds) {
            Entity a = findEntity(level, pair[0]);
            Entity b = findEntity(level, pair[1]);
            if (a == null || b == null) continue;
            renderLeash(pose, buf, a, b, partial, cam);
        }
        buf.endBatch(RenderType.leash());
    }

    private static Entity findEntity(ClientLevel level, UUID id) {
        for (Player p : level.players()) if (p.getUUID().equals(id)) return p;
        for (Entity e : level.entitiesForRendering()) if (e.getUUID().equals(id)) return e;
        return null;
    }

    private static void renderLeash(PoseStack pose, MultiBufferSource buffer, Entity from, Entity to, float partial, Vec3 cam) {
        Vec3 start = from.getRopeHoldPosition(partial);
        Vec3 end = to.getRopeHoldPosition(partial);
        pose.pushPose();
        pose.translate(start.x - cam.x, start.y - cam.y, start.z - cam.z);
        float dx = (float) (end.x - start.x);
        float dy = (float) (end.y - start.y);
        float dz = (float) (end.z - start.z);
        VertexConsumer vc = buffer.getBuffer(RenderType.leash());
        Matrix4f mat = pose.last().pose();
        float f3 = Mth.invSqrt(dx * dx + dz * dz) * 0.025F / 2.0F;
        float f4 = dz * f3;
        float f5 = dx * f3;
        int light = 15728880;
        for (int i = 0; i <= 24; ++i) addVertexPair(vc, mat, dx, dy, dz, light, 0.025F, 0.025F, f4, f5, i, false);
        for (int i = 24; i >= 0; --i) addVertexPair(vc, mat, dx, dy, dz, light, 0.025F, 0.0F, f4, f5, i, true);
        pose.popPose();
    }

    private static void addVertexPair(VertexConsumer vc, Matrix4f mat, float dx, float dy, float dz,
                                      int light, float yA, float yB, float lx, float lz, int index, boolean back) {
        float f = (float) index / 24.0F;
        float shade = index % 2 == (back ? 1 : 0) ? 0.7F : 1.0F;
        float r = 0.5F * shade, g = 0.4F * shade, b = 0.3F * shade;
        float x = dx * f;
        float y = dy > 0.0F ? dy * f * f : dy - dy * (1.0F - f) * (1.0F - f);
        float z = dz * f;
        vc.vertex(mat, x - lx, y + yB, z + lz).color(r, g, b, 1.0F).uv2(light).endVertex();
        vc.vertex(mat, x + lx, y + yA - yB, z - lz).color(r, g, b, 1.0F).uv2(light).endVertex();
    }
}
