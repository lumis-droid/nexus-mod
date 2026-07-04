package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rendu du bloc-source de Corruption : on n'affiche PAS un bloc « corruption » identifiable, on dessine
 * un bloc vanilla aléatoire qui change chaque seconde — exactement comme les blocs corrompus alentour.
 * Le point de départ est ainsi indiscernable du reste de la corruption.
 */
public class CorruptionBlockRenderer implements BlockEntityRenderer<CorruptionBlockEntity> {
    public CorruptionBlockRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(CorruptionBlockEntity be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null) return;
        long t = be.getLevel().getGameTime() / 20;
        long seed = t * 31 ^ be.getBlockPos().asLong();
        BlockState state = CorruptionBlockEntity.POOL[(int) Math.floorMod(seed, CorruptionBlockEntity.POOL.length)].defaultBlockState();
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buf, light, overlay);
    }
}
