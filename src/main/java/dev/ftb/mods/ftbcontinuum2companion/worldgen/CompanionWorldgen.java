package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeins;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CompanionWorldgen {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, CompanionRegistries.NAMESPACE);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, CompanionRegistries.NAMESPACE);

    public static final DeferredHolder<StructureType<?>, StructureType<VolcanoStructure>> VOLCANO_STRUCTURE =
            STRUCTURE_TYPES.register("volcano", () -> () -> VolcanoStructure.CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> VOLCANO_PIECE =
            STRUCTURE_PIECES.register("volcano", () -> (StructurePieceType) (context, tag) -> new VolcanoPiece(tag));

    private CompanionWorldgen() {}

    public static void init(IEventBus modBus) {
        STRUCTURE_TYPES.register(modBus);
        STRUCTURE_PIECES.register(modBus);
        OreVeins.init(modBus);
    }
}
