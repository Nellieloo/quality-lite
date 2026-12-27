package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

/** Realistic Bees (the size of the model) and Beenfo (bees and honey of a hive in the tooltip of its item). */
public final class ClientBees {
    public static void onRenderPre(RenderLivingEvent.Pre<?, ?> event) {
        if (!QLConfig.realisticBees || QLConfig.beeScale == 1.0 || !(event.getEntity() instanceof Bee)) return;
        float s = (float) QLConfig.beeScale;
        event.getPoseStack().pushPose();
        event.getPoseStack().scale(s, s, s);
    }

    public static void onRenderPost(RenderLivingEvent.Post<?, ?> event) {
        if (!QLConfig.realisticBees || QLConfig.beeScale == 1.0 || !(event.getEntity() instanceof Bee)) return;
        event.getPoseStack().popPose();
    }

    /** "Bees: 2/6" and "Honey Level: 3/5", in grey like the other tooltip lines of the newer game versions. */
    public static void onTooltip(ItemTooltipEvent event) {
        if (!QLConfig.beeInfo) return;
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.BEEHIVE) && !stack.is(Items.BEE_NEST)) return;
        int bees = 0;
        CompoundTag entity = stack.getTagElement("BlockEntityTag");
        if (entity != null) {
            ListTag list = entity.getList("Bees", 10);
            bees = list.size();
        }
        int honey = 0;
        CompoundTag state = stack.getTagElement("BlockStateTag");
        if (state != null) {
            try {
                honey = Integer.parseInt(state.getString("honey_level"));
            } catch (NumberFormatException ignored) {
            }
        }
        int max = QLConfig.realisticBees ? QLConfig.beesPerHive : 3;
        event.getToolTip().add(Component.translatable("qualitylite.beeinfo.bees", bees, max).withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable("qualitylite.beeinfo.honey", honey, 5).withStyle(ChatFormatting.GRAY));
    }

    private ClientBees() {}
}
