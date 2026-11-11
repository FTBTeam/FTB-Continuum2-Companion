package dev.ftb.mods.ftbcontinuum2companion.client;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.io.Reader;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ShaderBlockAliases {
    private static final Logger LOGGER = LoggerFactory.getLogger(ShaderBlockAliases.class);
    private static final ResourceLocation FILE =
            ResourceLocation.fromNamespaceAndPath("continuum2", "shader_block_aliases.json");

    private record Rule(List<ResourceLocation> like, List<String> blocks) {
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        ResourceLocation.CODEC.listOf().fieldOf("like").forGetter(Rule::like),
                        Codec.STRING.listOf().fieldOf("blocks").forGetter(Rule::blocks))
                .apply(instance, Rule::new));
    }

    private static final Codec<List<Rule>> FILE_CODEC =
            Rule.CODEC.listOf().fieldOf("aliases").codec();

    private ShaderBlockAliases() {}

    public static void apply(Object2IntMap<BlockState> stateIds) {
        if (stateIds == null || stateIds.isEmpty()) {
            return;
        }
        List<Rule> rules = load();
        for (Rule rule : rules) {
            OptionalShaderId target = shaderIdOf(rule, stateIds);
            if (!target.found()) {
                continue;
            }
            List<Pattern> patterns =
                    rule.blocks().stream().map(Pattern::compile).toList();
            int mapped = 0;
            for (Block block : BuiltInRegistries.BLOCK) {
                String id = BuiltInRegistries.BLOCK.getKey(block).toString();
                if (patterns.stream().noneMatch(p -> p.matcher(id).matches())) {
                    continue;
                }
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    stateIds.put(state, target.id());
                }
                mapped++;
            }
            LOGGER.info("[continuum2] shader id {} given to {} block(s) like {}", target.id(), mapped, target.like());
        }
    }

    private record OptionalShaderId(boolean found, int id, ResourceLocation like) {}

    private static OptionalShaderId shaderIdOf(Rule rule, Object2IntMap<BlockState> stateIds) {
        for (ResourceLocation like : rule.like()) {
            Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(like);
            if (block.isEmpty()) {
                continue;
            }
            BlockState state = block.get().defaultBlockState();
            if (stateIds.containsKey(state)) {
                return new OptionalShaderId(true, stateIds.getInt(state), like);
            }
        }
        return new OptionalShaderId(false, 0, null);
    }

    private static List<Rule> load() {
        Optional<Resource> resource =
                Minecraft.getInstance().getResourceManager().getResource(FILE);
        if (resource.isEmpty()) {
            return List.of();
        }
        try (Reader reader = resource.get().openAsReader()) {
            return FILE_CODEC
                    .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .resultOrPartial(error -> LOGGER.warn("[continuum2] {}: {}", FILE, error))
                    .orElse(List.of());
        } catch (Exception e) {
            LOGGER.warn("[continuum2] could not read {}", FILE, e);
            return List.of();
        }
    }
}
