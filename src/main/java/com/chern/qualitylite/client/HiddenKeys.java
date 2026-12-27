package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.KeyMapping;

/** Which keys the user has hidden (see hide_key_binding). */
public final class HiddenKeys {
    public static boolean is(KeyMapping key) {
        if (!QLConfig.hideKeys) return false;
        return QLConfig.hiddenKeyNames.contains(key.getName()) || QLConfig.hiddenCategories.contains(key.getCategory());
    }

    private HiddenKeys() {}
}
