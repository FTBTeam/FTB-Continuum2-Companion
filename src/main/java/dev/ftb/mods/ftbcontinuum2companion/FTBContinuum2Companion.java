package dev.ftb.mods.ftbcontinuum2companion;

import dev.ftb.mods.ftbcontinuum2companion.admin.AdminSuperCoil;
import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentSystem;
import dev.ftb.mods.ftbcontinuum2companion.client.CompanionClient;
import dev.ftb.mods.ftbcontinuum2companion.command.CompanionCommands;
import dev.ftb.mods.ftbcontinuum2companion.compat.ChampionsSpawnFilter;
import dev.ftb.mods.ftbcontinuum2companion.compat.GoldenChickenBreeding;
import dev.ftb.mods.ftbcontinuum2companion.compat.ImmersiveMultiblockGate;
import dev.ftb.mods.ftbcontinuum2companion.compat.RemovedOutputGuard;
import dev.ftb.mods.ftbcontinuum2companion.compat.ShellAugmentRefresh;
import dev.ftb.mods.ftbcontinuum2companion.compat.SmelteryFloorSpawns;
import dev.ftb.mods.ftbcontinuum2companion.compat.TempadEraLock;
import dev.ftb.mods.ftbcontinuum2companion.compat.WildHostility;
import dev.ftb.mods.ftbcontinuum2companion.compat.ae2.AeCellItems;
import dev.ftb.mods.ftbcontinuum2companion.compat.ae2.MeteoriteCompass;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.CyberspaceArrivalGrace;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaces;
import dev.ftb.mods.ftbcontinuum2companion.compat.enderio.EnderCapacitors;
import dev.ftb.mods.ftbcontinuum2companion.compat.ftbeconomy.ExoticMatterCurrency;
import dev.ftb.mods.ftbcontinuum2companion.compat.ftbquests.QuestRewardEraGate;
import dev.ftb.mods.ftbcontinuum2companion.compat.hostilenetworks.SpawnerModelImprint;
import dev.ftb.mods.ftbcontinuum2companion.compat.hostilenetworks.TrainedModelFilter;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityCurveWriter;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityParkedTrains;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCitySeamConnections;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityTrackLinker;
import dev.ftb.mods.ftbcontinuum2companion.compat.mbtool.MiMultiblockStructures;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumTierContent;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.FeReceiverBridge;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.MiWrenchTool;
import dev.ftb.mods.ftbcontinuum2companion.compat.replication.ParadoxMatter;
import dev.ftb.mods.ftbcontinuum2companion.dino.Dinosaurs;
import dev.ftb.mods.ftbcontinuum2companion.drone.Drones;
import dev.ftb.mods.ftbcontinuum2companion.efab.EfabUpgrades;
import dev.ftb.mods.ftbcontinuum2companion.endgame.EndgameContent;
import dev.ftb.mods.ftbcontinuum2companion.explore.ExplorerMaps;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitRegistries;
import dev.ftb.mods.ftbcontinuum2companion.fluidlink.FluidLink;
import dev.ftb.mods.ftbcontinuum2companion.incursion.TemporalPatrols;
import dev.ftb.mods.ftbcontinuum2companion.lore.LoreContent;
import dev.ftb.mods.ftbcontinuum2companion.paradox.ParadoxItems;
import dev.ftb.mods.ftbcontinuum2companion.shells.TeamShellPurge;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVault;
import dev.ftb.mods.ftbcontinuum2companion.tori.Tori;
import dev.ftb.mods.ftbcontinuum2companion.travel.CrossEraTravelGuard;
import dev.ftb.mods.ftbcontinuum2companion.travel.DimensionViewDistance;
import dev.ftb.mods.ftbcontinuum2companion.variant.Variants;
import dev.ftb.mods.ftbcontinuum2companion.verifier.RecipeGraphCache;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.BiolithDimensions;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.CompanionWorldgen;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.DimensionMarkers;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.FluidSettleQueue;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.GameRuleDefaults;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.NetherOres;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(FTBContinuum2Companion.MOD_ID)
public class FTBContinuum2Companion {
    public static final String MOD_ID = "ftbcontinuum2companion";

    public FTBContinuum2Companion(IEventBus eventBus, ModContainer container) {
        CompanionConfig.register(container);
        CompanionRegistries.init(eventBus);
        ContinuumTierContent.init(eventBus);
        NetherOres.init(eventBus);
        MiWrenchTool.init(eventBus);
        EnderCapacitors.init(eventBus);
        FeReceiverBridge.init(eventBus);
        DimensionMarkers.init();
        FirepitRegistries.register(eventBus);
        XycraftBioResin.init(eventBus);
        CompanionWorldgen.init(eventBus);
        FluidSettleQueue.init();
        BiolithDimensions.init();
        GameRuleDefaults.init();
        TimeVault.init(eventBus);
        AdminSuperCoil.init(eventBus);
        FluidLink.init(eventBus);
        Tori.init(eventBus);
        EfabUpgrades.init(eventBus);
        EndgameContent.init(eventBus);
        LoreContent.init(eventBus);
        TemporalPatrols.init();
        dev.ftb.mods.ftbcontinuum2companion.incursion.IncursionContent.init(eventBus);
        dev.ftb.mods.ftbcontinuum2companion.virus.MachineVirus.init(eventBus);
        Drones.init(eventBus);
        Dinosaurs.init(eventBus);
        ExplorerMaps.init(eventBus);
        ParadoxItems.init(eventBus);
        Variants.init(eventBus);
        CrossEraTravelGuard.init();
        DimensionViewDistance.init();
        TeamShellPurge.init();
        CompanionCommands.init();
        RecipeGraphCache.init();
        WildHostility.init();
        SmelteryFloorSpawns.init();

        if (ModList.get().isLoaded("oritech")) {
            AugmentSystem.init(eventBus);
        }

        if (ModList.get().isLoaded("neosync")) {
            ShellAugmentRefresh.init();
        }

        if (ModList.get().isLoaded("cyberspace")) {
            CyberspaceArrivalGrace.init();
            TeamSpaces.init();
        }

        if (ModList.get().isLoaded("irregular_implements")) {
            GoldenChickenBreeding.init();
        }

        if (ModList.get().isLoaded("hostilenetworks")) {
            SpawnerModelImprint.init();
        }

        if (ModList.get().isLoaded("hostilenetworks") && ModList.get().isLoaded("ftbfiltersystem")) {
            TrainedModelFilter.init();
        }

        if (ModList.get().isLoaded("ftbquests")) {
            QuestRewardEraGate.init();
        }

        if (ModList.get().isLoaded("tempad")) {
            TempadEraLock.init();
        }

        if (ModList.get().isLoaded("ae2")) {
            AeCellItems.init();
            MeteoriteCompass.init();
        }

        if (ModList.get().isLoaded("replication")) {
            ParadoxMatter.init(eventBus);
        }

        if (ModList.get().isLoaded("ftbeconomy")) {
            ExoticMatterCurrency.init(eventBus);
        }

        if (ModList.get().isLoaded("champions")) {
            ChampionsSpawnFilter.init();
        }

        if (ModList.get().isLoaded("create") && ModList.get().isLoaded("lostcities")) {
            LostCityTrackLinker.init();
            LostCityCurveWriter.init();
            LostCityParkedTrains.init();
        }

        if (ModList.get().isLoaded("lostcities")) {
            LostCitySeamConnections.init();
        }

        if (ModList.get().isLoaded("immersiveengineering")) {
            ImmersiveMultiblockGate.init();
        }

        if (ModList.get().isLoaded("mbtool") && ModList.get().isLoaded("modern_industrialization")) {
            MiMultiblockStructures.init();
        }

        RemovedOutputGuard.init();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            CompanionClient.init(eventBus);
        }
    }
}
