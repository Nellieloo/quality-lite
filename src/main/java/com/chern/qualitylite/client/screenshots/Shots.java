// Screenshot Viewer by LGatodu47 (MIT License, see LICENSE_ScreenshotViewer_MIT.txt in the root of this jar) is the model for this
// screen: its buttons and icons, the layout of the list and the enlarged view. The code is written from scratch.
package com.chern.qualitylite.client.screenshots;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/** The screenshots in the game's screenshots folder, and their textures (loaded in the background, a few at a time). */
public final class Shots {
    /** One screenshot file. The texture exists while the picture is loaded. */
    public static final class Shot {
        public final Path file;
        public final long modified;
        ResourceLocation texture;
        public int width, height;
        boolean loading, failed;

        Shot(Path file, long modified) {
            this.file = file;
            this.modified = modified;
        }

        public String name() {
            return file.getFileName().toString();
        }

        public boolean ready() {
            return texture != null;
        }
    }

    private static final int KEEP = 60;
    private static final Map<Path, Shot> LOADED = new LinkedHashMap<>(16, 0.75f, true);

    public static Path folder() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
    }

    /** Newest first. A picture that is loaded keeps its Shot object, so the list is not loaded again after a refresh. */
    public static List<Shot> list() {
        List<Shot> out = new ArrayList<>();
        Path dir = folder();
        if (Files.isDirectory(dir)) {
            try (Stream<Path> files = Files.list(dir)) {
                files.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png")).forEach(p -> {
                    try {
                        Shot held = LOADED.get(p);
                        out.add(held != null ? held : new Shot(p, Files.getLastModifiedTime(p).toMillis()));
                    } catch (IOException ignored) {
                    }
                });
            } catch (IOException ignored) {
            }
        }
        out.sort(Comparator.comparingLong((Shot s) -> s.modified).reversed());
        return out;
    }

    /** Makes sure the picture is being loaded; once it is, {@link Shot#texture} is set. */
    public static void request(Shot shot) {
        if (shot.texture != null || shot.loading || shot.failed) return;
        shot.loading = true;
        LOADED.put(shot.file, shot);
        CompletableFuture.supplyAsync(() -> {
            try (InputStream in = Files.newInputStream(shot.file)) {
                return NativeImage.read(in);
            } catch (IOException | RuntimeException e) {
                return null;
            }
        }, Util.backgroundExecutor()).thenAccept(image -> Minecraft.getInstance().execute(() -> {
            shot.loading = false;
            if (image == null) {
                shot.failed = true;
                return;
            }
            shot.width = image.getWidth();
            shot.height = image.getHeight();
            shot.texture = Minecraft.getInstance().getTextureManager().register("qualitylite_shot", new DynamicTexture(image));
            evict();
        }));
    }

    /** Pictures that have not been looked at for a while give their memory back. */
    private static void evict() {
        while (LOADED.size() > KEEP) {
            var it = LOADED.entrySet().iterator();
            Shot oldest = it.next().getValue();
            it.remove();
            if (oldest.texture != null) {
                Minecraft.getInstance().getTextureManager().release(oldest.texture);
                oldest.texture = null;
            }
            oldest.loading = false;
        }
    }

    public static void touch(Shot shot) {
        LOADED.get(shot.file);
    }

    public static void forget(Shot shot) {
        Shot held = LOADED.remove(shot.file);
        if (held != null && held.texture != null) Minecraft.getInstance().getTextureManager().release(held.texture);
        shot.texture = null;
    }

    private Shots() {}
}
