package com.nexus;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.lwjgl.glfw.GLFW;

/** Touches du mod (cote client). */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = NexusMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class NexusKeys {
    public static KeyMapping REEL;
    public static KeyMapping POUVOIR;

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent e) {
        REEL = new KeyMapping("key.nexus.reel", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.nexus");
        e.register(REEL);
        POUVOIR = new KeyMapping("key.nexus.pouvoir", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.nexus");
        e.register(POUVOIR);
    }
}
