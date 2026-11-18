package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import mekanism.api.MekanismAPITags;
import mekanism.api.tier.BaseTier;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeUpgradeable;
import mekanism.common.item.ItemTierInstaller;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class MekanismTierInstallers {
    static final ResourceLocation TYPE = ResourceLocation.parse("mekanism:tier_installing");

    private static final Logger LOGGER = LoggerFactory.getLogger(MekanismTierInstallers.class);

    private MekanismTierInstallers() {}

    static List<GraphRecipe> recipes() {
        if (!ModList.get().isLoaded("mekanism")) {
            return List.of();
        }
        try {
            return Probe.recipes();
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("[verifier] cannot read Mekanism tier installer upgrades, leaving them out of the graph", e);
            return List.of();
        }
    }

    private static final class Probe {
        private static List<GraphRecipe> recipes() {
            List<ItemTierInstaller> installers = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item instanceof ItemTierInstaller installer) {
                    installers.add(installer);
                }
            }
            List<GraphRecipe> out = new ArrayList<>();
            for (Block block : BuiltInRegistries.BLOCK) {
                Holder<Block> holder = block.builtInRegistryHolder();
                AttributeUpgradeable upgradeable = Attribute.get(holder, AttributeUpgradeable.class);
                Item from = block.asItem();
                if (upgradeable == null
                        || from == Items.AIR
                        || block.defaultBlockState().is(MekanismAPITags.Blocks.BLACKLIST_INSTALLER_UPGRADEABLE)) {
                    continue;
                }
                BaseTier current = Attribute.getBaseTier(holder);
                for (ItemTierInstaller installer : installers) {
                    if (installer.getFromTier() != current || installer.getToTier() == current) {
                        continue;
                    }
                    BlockState result = upgradeable.upgradeResult(block.defaultBlockState(), installer.getToTier());
                    Item to = result.getBlock().asItem();
                    if (result.getBlock() == block || to == Items.AIR) {
                        continue;
                    }
                    ResourceLocation target = BuiltInRegistries.ITEM.getKey(to);
                    out.add(new GraphRecipe(
                            ResourceLocation.fromNamespaceAndPath(
                                    target.getNamespace(), "tier_installer/" + target.getPath()),
                            TYPE,
                            List.of(Set.of(Node.of(from)), Set.of(Node.of(installer))),
                            Set.of(Node.of(to))));
                }
            }
            return out;
        }
    }
}
