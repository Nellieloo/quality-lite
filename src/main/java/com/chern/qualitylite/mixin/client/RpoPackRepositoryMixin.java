package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.rpo.PackOverrides;
import com.google.common.collect.Lists;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** The overrides are applied to every pack as soon as the list of the available packs is made. */
@Mixin(PackRepository.class)
public abstract class RpoPackRepositoryMixin {
    @Shadow private Map<String, Pack> available;

    private boolean ql$isGameRepository() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && (Object) this == mc.getResourcePackRepository();
    }

    @Inject(method = "reload", at = @At("TAIL"))
    private void ql$applyOverrides(CallbackInfo ci) {
        if (ql$isGameRepository()) available.values().forEach(PackOverrides::applyPackOverride);
    }

    /** Packs placed at the bottom stay under the others, but the vanilla pack is the lowest of them. */
    @Inject(method = "rebuildSelected", at = @At("RETURN"), cancellable = true)
    private void ql$vanillaFirst(Collection<String> ids, CallbackInfoReturnable<List<Pack>> cir) {
        if (!ql$isGameRepository()) return;
        List<Pack> packs = cir.getReturnValue();
        int index = 0;
        while (index < packs.size()) {
            if (packs.get(index).getDefaultPosition() != Pack.Position.BOTTOM) return;
            if (packs.get(index).getId().equals("vanilla")) break;
            index++;
        }
        if (index > 0 && index < packs.size()) {
            packs = Lists.newArrayList(packs);
            packs.add(0, packs.remove(index));
            cir.setReturnValue(packs);
        }
    }
}
