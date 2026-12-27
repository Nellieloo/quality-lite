package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.QualityLite;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** The background blur of newer versions, done with the blur post effect this version already ships with. */
public final class ScreenBlur {
    private static PostChain chain;
    private static int width, height;
    private static ResourceManager manager;
    private static boolean failed;

    private static boolean done;

    /** A new frame starts: the blur may be drawn again (some screens call renderBackground more than once; it would be blurred twice and flicker). */
    public static void newFrame() {
        done = false;
    }

    public static void apply() {
        Minecraft mc = Minecraft.getInstance();
        if (done || !QLConfig.menuBlur || failed || mc.level == null || QLConfig.blurRadius <= 0) return;
        float radius = QLConfig.blurRadius * MenuFx.blurFade();
        if (radius < 1F) return;
        try {
            int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
            if (chain == null || manager != mc.getResourceManager()) {
                if (chain != null) chain.close();
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
                        new ResourceLocation("shaders/post/blur.json"));
                manager = mc.getResourceManager();
                width = 0;
            }
            if (w != width || h != height) {
                chain.resize(w, h);
                width = w;
                height = h;
            }
            done = true;
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            for (net.minecraft.client.renderer.PostPass pass : ((com.chern.qualitylite.mixin.client.PostChainAccessor) chain).ql$passes()) {
                pass.getEffect().safeGetUniform("Radius").set(radius);
            }
            chain.process(mc.getFrameTime());
            // the state the screen is drawn in (as GameRenderer leaves it after a post effect)
            mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        } catch (Exception e) {
            failed = true;
            QualityLite.LOGGER.warn("The menu blur could not be set up and is switched off", e);
        }
    }

    private ScreenBlur() {}
}
