package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Clean View: the particles of your own potion effects are not spawned while you look through your own eyes. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Redirect(method = "tickEffects",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void ql$cleanView(Level level, ParticleOptions particle, double x, double y, double z,
                              double dx, double dy, double dz) {
        if (QLConfig.cleanView) {
            Minecraft mc = Minecraft.getInstance();
            if ((Object) this == mc.player && mc.options.getCameraType().isFirstPerson()) return;
        }
        level.addParticle(particle, x, y, z, dx, dy, dz);
    }
}
