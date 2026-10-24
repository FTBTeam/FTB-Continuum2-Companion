package dev.ftb.mods.ftbcontinuum2companion.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OverridePack {
    private static final Logger LOGGER = LoggerFactory.getLogger(OverridePack.class);
    private static final String ID = "continuum2/overrides";
    private static final String FOLDER = "Continuum_Overrides";

    private OverridePack() {}

    public static void addPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        Path root = FMLPaths.GAMEDIR.get().resolve("resourcepacks").resolve(FOLDER);
        if (!Files.isDirectory(root)) {
            LOGGER.warn("[overrides] {} is missing, so no pack asset overrides are loaded", root);
            return;
        }
        PackLocationInfo info = new PackLocationInfo(
                ID, Component.translatable("pack.continuum2.overrides"), PackSource.BUILT_IN, Optional.empty());
        Pack pack = Pack.readMetaAndCreate(
                info,
                new PathPackResources.PathResourcesSupplier(root),
                PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, true));
        if (pack == null) {
            LOGGER.warn("[overrides] {} has no readable pack.mcmeta, so no pack asset overrides are loaded", root);
            return;
        }
        event.addRepositorySource(consumer -> consumer.accept(pack));
    }
}
