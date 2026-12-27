package com.chern.qualitylite.magic;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Implemented by the enchanting table block entity (mixin): the item and the lapis lazuli that lie on the table. */
public interface TableItems {
    ItemStack ql$get(int slot);

    void ql$take(Container into);

    void ql$put(Container from);
}
