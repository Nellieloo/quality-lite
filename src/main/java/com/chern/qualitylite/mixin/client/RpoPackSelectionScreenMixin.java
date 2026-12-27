package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.rpo.PackOverrides;
import com.chern.qualitylite.rpo.PackScreenAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.stream.Stream;

/** Hidden packs are left out of the lists of the screen. */
@Mixin(PackSelectionScreen.class)
public abstract class RpoPackSelectionScreenMixin implements PackScreenAccess {
    @Shadow @Final private PackSelectionModel model;

    @Shadow
    abstract void populateLists();

    @Override
    public PackSelectionModel ql$model() {
        return model;
    }

    @Override
    public void ql$populate() {
        populateLists();
    }

    @ModifyVariable(method = "updateList", at = @At("HEAD"), argsOnly = true)
    private Stream<PackSelectionModel.Entry> ql$hide(Stream<PackSelectionModel.Entry> entries) {
        if (((PackModelAccessor) model).ql$repository() != Minecraft.getInstance().getResourcePackRepository()) return entries;
        return entries.filter(entry -> {
            Boolean hidden = PackOverrides.getOverride(entry.getId()).hidden();
            return hidden == null || !hidden;
        });
    }
}
