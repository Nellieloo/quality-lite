package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.QLNet;
import com.chern.qualitylite.magic.TableItems;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * The item and the lapis stay in the table, a button rerolls the offers (button id 3), the server can tell the client all the enchantments of an offer.
 */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin extends AbstractContainerMenu {
    private static final int REROLL_BUTTON = 3;

    @Shadow @Final private Container enchantSlots;
    @Shadow @Final private ContainerLevelAccess access;
    @Shadow @Final private DataSlot enchantmentSeed;
    @Shadow @Final public int[] costs;
    @Unique private Player ql$player;

    @Shadow
    private List<EnchantmentInstance> getEnchantmentList(net.minecraft.core.RegistryAccess registries, ItemStack stack, int slot, int cost) {
        throw new AssertionError();
    }

    private EnchantmentMenuMixin() {
        super(null, 0);
    }

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void ql$fromTable(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        ql$player = inventory.player;
        if (!QLConfig.magicKeep) return;
        access.execute((level, pos) -> {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof TableItems table) table.ql$take(enchantSlots);
        });
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void ql$toTable(Player player, CallbackInfo ci) {
        if (!QLConfig.magicKeep) return;
        access.execute((level, pos) -> {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof TableItems table) table.ql$put(enchantSlots);
        });
    }

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void ql$reroll(Player player, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button != REROLL_BUTTON) return;
        cir.setReturnValue(ql$doReroll(player));
    }

    @Unique
    private boolean ql$doReroll(Player player) {
        if (!QLConfig.magicReroll || enchantSlots.getItem(0).isEmpty()) return false;
        if (costs[0] <= 0 && costs[1] <= 0 && costs[2] <= 0) return false;
        boolean free = player.getAbilities().instabuild;
        int levels = QLConfig.magicRerollLevels, lapis = QLConfig.magicRerollLapis;
        ItemStack lapisStack = enchantSlots.getItem(1);
        if (!free && (player.experienceLevel < levels || (lapis > 0 && lapisStack.getCount() < lapis))) return false;
        if (!free) {
            if (levels > 0) player.giveExperienceLevels(-levels);
            if (lapis > 0) {
                lapisStack.shrink(lapis);
                if (lapisStack.isEmpty()) enchantSlots.setItem(1, ItemStack.EMPTY);
            }
        }
        enchantmentSeed.set(player.getRandom().nextInt());
        slotsChanged(enchantSlots);
        return true;
    }

    /** With the option on, the player is told every enchantment of every offer, not only the one clue. */
    @Inject(method = "slotsChanged", at = @At("RETURN"))
    private void ql$sendHints(Container container, CallbackInfo ci) {
        if (!QLConfig.magicShowAll || container != enchantSlots || !(ql$player instanceof ServerPlayer player)) return;
        ItemStack stack = enchantSlots.getItem(0);
        if (stack.isEmpty()) return;
        List<List<QLNet.HintLine>> offers = new ArrayList<>();
        access.execute((level, pos) -> {
            for (int slot = 0; slot < 3; slot++) {
                List<QLNet.HintLine> lines = new ArrayList<>();
                if (costs[slot] > 0) {
                    for (EnchantmentInstance instance : getEnchantmentList(level.registryAccess(), stack, slot, costs[slot])) lines.add(new QLNet.HintLine(instance.enchantment.unwrapKey().map(k -> k.location().toString()).orElse(""), instance.level));
                }
                offers.add(lines);
            }
        });
        if (offers.size() == 3) QLNet.sendHint(player, containerId, offers);
    }
}
