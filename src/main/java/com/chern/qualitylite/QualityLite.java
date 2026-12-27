package com.chern.qualitylite;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(QualityLite.MOD_ID)
public final class QualityLite {
    public static final String MOD_ID = "qualitylite";
    public static final Logger LOGGER = LogUtils.getLogger();

    public QualityLite() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, QLConfig.SPEC, MOD_ID + ".toml");
        modBus.addListener((ModConfigEvent.Loading e) -> QLConfig.onLoad(e));
        modBus.addListener((ModConfigEvent.Reloading e) -> QLConfig.onLoad(e));
        // item tags are bound after the config is loaded and again on every datapack reload
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> StackSizes.invalidate());
        MinecraftForge.EVENT_BUS.addListener(FallEffects::onFall);
        MinecraftForge.EVENT_BUS.addListener(Campfires::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(BoatRules::onMount);
        MinecraftForge.EVENT_BUS.addListener(BoatRules::onDamage);
        QLNet.init();
        com.chern.qualitylite.chop.QLBlocks.BLOCKS.register(modBus);
        com.chern.qualitylite.chop.QLBlocks.ENTITIES.register(modBus);
        MinecraftForge.EVENT_BUS.addListener(TreeChop::onBreak);
        MinecraftForge.EVENT_BUS.addListener(TreeChop::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(TreeChop::onClone);
        MinecraftForge.EVENT_BUS.addListener(TreeChop::onLogin);
        MinecraftForge.EVENT_BUS.addListener(ThornyBush::onAttack);
        MinecraftForge.EVENT_BUS.addListener(Poses::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(Poses::onMount);
        MinecraftForge.EVENT_BUS.addListener(Poses::onLogout);
        MinecraftForge.EVENT_BUS.addListener(Poses::onEntityJoin);
        MinecraftForge.EVENT_BUS.addListener(Poses::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(UniversalBoneMeal::onBonemeal);
        MinecraftForge.EVENT_BUS.addListener(RaidTotems::onDrops);
        MinecraftForge.EVENT_BUS.addListener(RaidTotems::onDamage);
        MinecraftForge.EVENT_BUS.addListener(HarderSpawners::onBreakSpeed);
        MinecraftForge.EVENT_BUS.addListener(HarderSpawners::onPlace);
        MinecraftForge.EVENT_BUS.addListener(HarderSpawners::onBucket);
        MinecraftForge.EVENT_BUS.addListener(HarderSpawners::onSpawn);
        MinecraftForge.EVENT_BUS.addListener(Aggro::onDamage);
        MinecraftForge.EVENT_BUS.addListener(Aggro::onTick);
        MinecraftForge.EVENT_BUS.addListener(Aggro::onUse);
        QLEnchants.ENCHANTMENTS.register(modBus);
        MinecraftForge.EVENT_BUS.addListener(Bees::onSize);
        MinecraftForge.EVENT_BUS.addListener(Bees::onSpawn);
        MinecraftForge.EVENT_BUS.addListener(Bees::onAttack);
        MinecraftForge.EVENT_BUS.addListener(Bees::onTick);
        MinecraftForge.EVENT_BUS.addListener(FallingSnow::onServerTick);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.PlayerTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END && e.player instanceof net.minecraft.server.level.ServerPlayer player) Climb.tick(player);
        });
        WorldRules.register();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.chern.qualitylite.client.ClientInit.init();
        }
    }
}
