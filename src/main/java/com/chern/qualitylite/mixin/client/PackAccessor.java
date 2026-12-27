package com.chern.qualitylite.mixin.client;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Pack.class)
public interface PackAccessor {
    @Mutable @Accessor("title") void ql$setTitle(Component title);
    @Mutable @Accessor("description") void ql$setDescription(Component description);
    @Mutable @Accessor("compatibility") void ql$setCompatibility(PackCompatibility compatibility);
    @Mutable @Accessor("defaultPosition") void ql$setDefaultPosition(Pack.Position position);
    @Mutable @Accessor("required") void ql$setRequired(boolean required);
    @Mutable @Accessor("fixedPosition") void ql$setFixedPosition(boolean fixed);
    @Mutable @Accessor("hidden") void ql$setHidden(boolean hidden);
}
