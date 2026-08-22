package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;

public record MachineSet(String reason, Map<String, List<ResourceLocation>> machines) {
    public static final Codec<MachineSet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.optionalFieldOf("reason", "").forGetter(MachineSet::reason),
        Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC.listOf())
            .optionalFieldOf("machines", Map.of()).forGetter(MachineSet::machines)
    ).apply(instance, MachineSet::new));
}
