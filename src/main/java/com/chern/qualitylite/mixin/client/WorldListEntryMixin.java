package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.client.PlayTimes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** World Play Time: the time played is drawn on every entry of the world list. */
@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class WorldListEntryMixin {
    @Shadow @Final private LevelSummary summary;

    @Inject(method = "render", at = @At("TAIL"))
    private void ql$playTime(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY,
                             boolean hovered, float partialTick, CallbackInfo ci) {
        if (QLConfig.worldPlayTime) PlayTimes.render(graphics, summary.getLevelId(), left, top, width);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void ql$timeFormat(double mouseX, double mouseY, int button, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (QLConfig.worldPlayTime && button == 0 && PlayTimes.click(summary.getLevelId(), mouseX, mouseY)) cir.setReturnValue(true);
    }
}
