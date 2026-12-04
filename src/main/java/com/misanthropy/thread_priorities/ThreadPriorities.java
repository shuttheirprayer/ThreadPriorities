package com.misanthropy.thread_priorities;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod("thread_priorities")
public final class ThreadPriorities {
    public ThreadPriorities(IEventBus modBus, ModContainer container) {
        if (!FMLEnvironment.dist.isClient()) {
            return;
        }
        container.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
        modBus.addListener((ModConfigEvent event) -> {
            if (event.getConfig().getSpec() == Config.SPEC) {
                Config.apply();
            }
        });
        NeoForge.EVENT_BUS.addListener(ThreadPriorities::tick);
        Scanner.start();
    }

    private static boolean found;
    private static int renderLevel = Win.OFF;

    private static void tick(ClientTickEvent.Pre event) {
        boolean active = Minecraft.getInstance().isWindowActive();
        Scanner.active = active;
        int render = Scanner.render;
        int level = render == Win.OFF ? Win.OFF : Scanner.critical && active ? Win.TIME_CRITICAL : render;
        if (level != renderLevel) {
            Thread thread = Thread.currentThread();
            boolean lowered = renderLevel == Win.TIME_CRITICAL;
            renderLevel = level;
            if (level != Win.OFF && (lowered || thread.getPriority() < render)) {
                thread.setPriority(Math.max(thread.getPriority(), render));
                Scanner.LOGGER.info("render thread priority set to {}", thread.getPriority());
            }
            if (level == Win.TIME_CRITICAL && Win.current(Win.TIME_CRITICAL)) {
                Scanner.LOGGER.info("render thread priority set to time critical while the window is focused");
            }
        }
        if (found) {
            return;
        }
        found = true;
        try {
            Win.driverFunction(org.lwjgl.opengl.GL.getCapabilities().glBindFramebuffer);
        } catch (Throwable ignored) {
        }
    }
}
