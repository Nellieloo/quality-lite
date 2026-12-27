package com.chern.qualitylite.rpo;

import net.minecraft.client.gui.screens.packs.PackSelectionModel;

/** Implemented by the mixin of the pack selection screen. */
public interface PackScreenAccess {
    PackSelectionModel ql$model();

    void ql$populate();
}
