package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.rpo.PackOverrides;
import net.minecraft.client.Options;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** The first time the game starts (the list of packs in options.txt is empty) the default packs are turned on. */
@Mixin(Options.class)
public abstract class RpoOptionsMixin {
    @Shadow public List<String> resourcePacks;
    @Shadow public List<String> incompatibleResourcePacks;
    @Unique private boolean ql$wasEmpty;

    @Inject(method = "load()V", at = @At("RETURN"))
    private void ql$defaults(CallbackInfo ci) {
        if (!resourcePacks.isEmpty()) return;
        ql$wasEmpty = true;
        List<String> defaults = PackOverrides.getDefaultResourcePacks(false);
        resourcePacks.removeAll(defaults);
        resourcePacks.addAll(defaults);
    }

    /** Default packs of an older format stay on: they are marked as known to be incompatible, so vanilla keeps them. */
    @Inject(method = "loadSelectedResourcePacks", at = @At("HEAD"))
    private void ql$keepIncompatible(PackRepository repository, CallbackInfo ci) {
        if (!ql$wasEmpty) return;
        ql$wasEmpty = false;
        for (String id : PackOverrides.getDefaultResourcePacks(false)) {
            Pack pack = repository.getPack(id);
            if (pack == null && !id.startsWith("file/")) pack = repository.getPack("file/" + id);
            if (pack != null && !pack.getCompatibility().isCompatible()) incompatibleResourcePacks.add(id);
        }
    }
}
