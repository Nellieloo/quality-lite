package com.chern.qualitylite.mixin.client;

import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(PackSelectionModel.class)
public interface PackModelAccessor {
    @Accessor("repository") PackRepository ql$repository();
    @Accessor("selected") List<Pack> ql$selected();
}
