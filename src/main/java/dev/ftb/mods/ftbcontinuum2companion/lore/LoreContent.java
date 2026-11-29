package dev.ftb.mods.ftbcontinuum2companion.lore;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class LoreContent {
    public static final DeferredBlock<UnloggedVaultBlock> UNLOGGED_VAULT = CompanionRegistries.BLOCKS.register(
            "unlogged_vault",
            () -> new UnloggedVaultBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.NETHERITE_BLOCK)));

    private LoreContent() {}

    public static void init() {}
}
