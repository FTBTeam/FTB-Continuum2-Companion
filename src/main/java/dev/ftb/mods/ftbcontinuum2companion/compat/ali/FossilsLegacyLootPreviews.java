package dev.ftb.mods.ftbcontinuum2companion.compat.ali;

import com.yanny.ali.api.AliEntrypoint;
import com.yanny.ali.api.ICommonRegistry;
import com.yanny.ali.api.IPlugin;
import dev.ftb.mods.ftbcontinuum2companion.FTBContinuum2Companion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.neoforged.fml.ModList;

@AliEntrypoint
public final class FossilsLegacyLootPreviews implements IPlugin {
    private static final String FOSSILS_LEGACY = "fossilslegacy";

    @Override
    public String getModId() {
        return FTBContinuum2Companion.MOD_ID;
    }

    @Override
    public void registerCommon(ICommonRegistry registry) {
        if (!ModList.get().isLoaded(FOSSILS_LEGACY)) return;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (FOSSILS_LEGACY.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace())) {
                registry.registerEntityVariants(type, level -> DinosaurPreview.create(type, level));
            }
        }
    }
}
