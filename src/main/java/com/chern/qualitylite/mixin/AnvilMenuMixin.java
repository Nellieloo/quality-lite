package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.anvil.AnvilEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla empties the whole right-hand slot when a book is combined. With stackable books that would
 * delete the entire stack, so only one item is consumed. Also the rules of Easy Anvils: the items on the anvil come to the screen,
 * the price of repairs does not grow, renaming has a fixed price, a free result can be taken.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Shadow public int repairItemCountCost;
    @Shadow private String itemName;
    @Shadow @Final private DataSlot cost;

    private AnvilMenuMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access) {
        super(type, id, inventory, access);
    }

    @Redirect(method = "onTake",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;setItem(ILnet/minecraft/world/item/ItemStack;)V", ordinal = 3))
    private void ql$consumeOne(Container inputs, int slot, ItemStack replacement) {
        ItemStack right = inputs.getItem(slot);
        if (right.getCount() > 1) {
            right.shrink(1);
            inputs.setItem(slot, right);
        } else {
            inputs.setItem(slot, replacement);
        }
    }

    /** The items that lie on the anvil come to the slots of the screen. */
    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void ql$fromAnvil(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        if (!QLConfig.anvilKeep) return;
        access.execute((level, pos) -> {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof AnvilEntity anvil) anvil.take(inputSlots);
        });
    }

    /** The price of the next repair does not grow. */
    @Inject(method = "calculateIncreasedRepairCost", at = @At("HEAD"), cancellable = true)
    private static void ql$noGrowth(int old, CallbackInfoReturnable<Integer> cir) {
        if (QLConfig.anvilNoGrowth) cir.setReturnValue(old);
    }

    /** Renaming alone: a fixed price, whatever the item has been through. */
    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void ql$rename(CallbackInfo ci) {
        if (QLConfig.anvilRenameCost < 0) return;
        ItemStack left = inputSlots.getItem(0);
        if (left.isEmpty() || !inputSlots.getItem(1).isEmpty()) return;
        String name = itemName;
        boolean named = name != null && !name.isBlank();
        boolean set = named && !name.equals(left.getHoverName().getString());
        boolean remove = !named && left.has(DataComponents.CUSTOM_NAME);
        if (!set && !remove) return;
        ItemStack result = left.copy();
        if (set) {
            result.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        } else {
            result.remove(DataComponents.CUSTOM_NAME);
        }
        repairItemCountCost = 0;
        resultSlots.setItem(0, result);
        cost.set(QLConfig.anvilRenameCost);
        broadcastChanges();
        ci.cancel();
    }

    /** A repair that adds no enchantment can be free. */
    @Inject(method = "createResult", at = @At("RETURN"))
    private void ql$freeRepair(CallbackInfo ci) {
        if (!QLConfig.anvilFreeRepair) return;
        ItemStack result = resultSlots.getItem(0);
        ItemStack left = inputSlots.getItem(0);
        if (result.isEmpty() || left.isEmpty() || inputSlots.getItem(1).isEmpty()) return;
        if (!result.getHoverName().equals(left.getHoverName())) return;
        if (!EnchantmentHelper.getEnchantmentsForCrafting(result).equals(EnchantmentHelper.getEnchantmentsForCrafting(left)) || !java.util.Objects.equals(result.get(DataComponents.STORED_ENCHANTMENTS), left.get(DataComponents.STORED_ENCHANTMENTS))) return;
        cost.set(0);
    }

    /** A result that costs nothing can be taken (vanilla wants a cost above zero). */
    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void ql$freePickup(Player player, boolean hasResult, CallbackInfoReturnable<Boolean> cir) {
        if (hasResult && cost.get() == 0) cir.setReturnValue(true);
    }
}
