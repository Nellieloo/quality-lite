package com.chern.qualitylite.mixin.client;

import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Pack.class)
public interface PackAccessor {
    @Mutable @Accessor("location") void ql$setLocation(PackLocationInfo location);
    @Mutable @Accessor("selectionConfig") void ql$setSelectionConfig(PackSelectionConfig config);
    @Mutable @Accessor("metadata") void ql$setMetadata(Pack.Metadata metadata);
    @Accessor("metadata") Pack.Metadata ql$metadata();
}
