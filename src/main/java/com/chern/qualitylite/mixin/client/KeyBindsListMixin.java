package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.ClientTweaks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Arrays;

/** The controls list leaves out the keys of the features that are switched off in the config. */
@Mixin(KeyBindsList.class)
public abstract class KeyBindsListMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lorg/apache/commons/lang3/ArrayUtils;clone([Ljava/lang/Object;)[Ljava/lang/Object;"))
    private Object[] ql$hideDisabledKeys(Object[] keys) {
        return Arrays.stream((KeyMapping[]) keys).filter(key -> !ClientTweaks.isHidden(key)).toArray(KeyMapping[]::new);
    }
}
