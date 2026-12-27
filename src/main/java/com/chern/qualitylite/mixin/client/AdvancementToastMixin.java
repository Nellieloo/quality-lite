package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.client.FancyToasts;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AdvancementToast.class)
public abstract class AdvancementToastMixin {
    @Shadow @Final private AdvancementHolder advancement;
    @Shadow private boolean playedSound;
    @Unique private final FancyToasts.State ql$state = new FancyToasts.State();

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void ql$fancy(GuiGraphics g, ToastComponent tc, long t, CallbackInfoReturnable<Toast.Visibility> cir) {
        if (!QLConfig.fancyToasts) return;
        DisplayInfo info = advancement.value().display().orElse(null);
        if (info == null) return;
        AdvancementType f = info.getType();
        int type = f == AdvancementType.CHALLENGE ? 2 : f == AdvancementType.GOAL ? 1 : 0;
        playedSound = true;   // the toast plays its own sound when its turn comes
        cir.setReturnValue(FancyToasts.render(g, tc, t, type, f.getDisplayName(), info.getTitle(), info.getIcon(), ql$state));
    }
}
