package com.chern.qualitylite;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(QualityLite.MOD_ID)
public final class QualityLite {
    public static final String MOD_ID = "qualitylite";
    public static final Logger LOGGER = LogUtils.getLogger();

    public QualityLite(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, QLConfig.SPEC, MOD_ID + ".toml");
        modBus.addListener((ModConfigEvent.Loading e) -> QLConfig.onLoad(e));
        modBus.addListener((ModConfigEvent.Reloading e) -> QLConfig.onLoad(e));
        // item tags are bound after the config is loaded and again on every datapack reload
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> StackSizes.invalidate());
        NeoForge.EVENT_BUS.addListener(FallEffects::onFall);
        NeoForge.EVENT_BUS.addListener(Campfires::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(BoatRules::onMount);
        NeoForge.EVENT_BUS.addListener(BoatRules::onDamage);
        modBus.addListener(QLNet::register);
        com.chern.qualitylite.chop.QLBlocks.BLOCKS.register(modBus);
        com.chern.qualitylite.chop.QLBlocks.ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.addListener(TreeChop::onBreak);
        NeoForge.EVENT_BUS.addListener(TreeChop::onServerTick);
        NeoForge.EVENT_BUS.addListener(TreeChop::onClone);
        NeoForge.EVENT_BUS.addListener(TreeChop::onLogin);
        NeoForge.EVENT_BUS.addListener(ThornyBush::onAttack);
        NeoForge.EVENT_BUS.addListener(Poses::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Poses::onMount);
        NeoForge.EVENT_BUS.addListener(Poses::onLogout);
        NeoForge.EVENT_BUS.addListener(Poses::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(Poses::onServerTick);
        NeoForge.EVENT_BUS.addListener(UniversalBoneMeal::onBonemeal);
        NeoForge.EVENT_BUS.addListener(RaidTotems::onDrops);
        NeoForge.EVENT_BUS.addListener(RaidTotems::onDamage);
        NeoForge.EVENT_BUS.addListener(HarderSpawners::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener(HarderSpawners::onPlace);
        NeoForge.EVENT_BUS.addListener(HarderSpawners::onBucket);
        NeoForge.EVENT_BUS.addListener(HarderSpawners::onSpawn);
        NeoForge.EVENT_BUS.addListener(Aggro::onDamage);
        NeoForge.EVENT_BUS.addListener(Aggro::onTick);
        NeoForge.EVENT_BUS.addListener(Aggro::onUse);
        NeoForge.EVENT_BUS.addListener(Bees::onJoin);
        NeoForge.EVENT_BUS.addListener(Bees::onSpawn);
        NeoForge.EVENT_BUS.addListener(Bees::onAttack);
        NeoForge.EVENT_BUS.addListener(Bees::onTick);
        NeoForge.EVENT_BUS.addListener(FallingSnow::onServerTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) Climb.tick(player);
        });
        WorldRules.register();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.chern.qualitylite.client.ClientInit.init(modBus);
            com.chern.qualitylite.client.ClientInit.registerConfigScreen(container);
        }
    }
}
