package dev.ftb.mods.ftbcontinuum2companion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitBlock;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitBlockEntity;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitRecipe;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitRegistries;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitStructure;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.NeoForge;

public final class FirepitBuildPreview {
    private static final int RANGE = 16;
    private static final int REFRESH_TICKS = 10;
    private static final float PULSE_TICKS = 40.0F;
    private static final RenderType GHOST = RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS);

    private record Ghost(BlockPos pos, BlockState state, boolean held, boolean chamber) {}

    private static List<Ghost> ghosts = List.of();
    private static List<BlockPos> invalid = List.of();
    private static int cooldown;

    private FirepitBuildPreview() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(FirepitBuildPreview::tick);
        NeoForge.EVENT_BUS.addListener(FirepitBuildPreview::render);
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || !CompanionConfig.firepitBuildPreview()) {
            ghosts = List.of();
            invalid = List.of();
            return;
        }
        if (--cooldown > 0) return;
        cooldown = REFRESH_TICKS;
        refresh(minecraft.level, minecraft.player, minecraft.hitResult);
    }

    private static void refresh(ClientLevel level, Player player, HitResult hit) {
        Block held = heldBlock(player);
        List<RecipeHolder<FirepitRecipe>> recipes = FirepitStructure.recipes(level);
        boolean heldFires = held != null && FirepitStructure.findRecipe(held.defaultBlockState(), recipes) != null;
        boolean building = holdsPreviewTool(player)
                || heldFires
                || held != null
                        && (held.defaultBlockState().is(FirepitRegistries.FIREPIT_HULL)
                                || held.defaultBlockState().is(FirepitRegistries.FIREPIT_FLOOR)
                                || held == FirepitRegistries.FIREPIT.get());
        BlockPos targeted = hit instanceof BlockHitResult blockHit
                        && hit.getType() == HitResult.Type.BLOCK
                        && level.getBlockState(blockHit.getBlockPos()).is(FirepitRegistries.FIREPIT.get())
                ? blockHit.getBlockPos()
                : null;
        List<BlockPos> firepits = new ArrayList<>();
        if (building) firepits.addAll(nearbyFirepits(level, player));
        else if (targeted != null) firepits.add(targeted);
        List<Ghost> nextGhosts = new ArrayList<>();
        List<BlockPos> nextInvalid = new ArrayList<>();
        if (!firepits.isEmpty()) {
            BlockState chamberSample = heldFires ? held.defaultBlockState() : firstInput(recipes);
            for (BlockPos origin : firepits) {
                BlockState firepit = level.getBlockState(origin);
                if (!firepit.is(FirepitRegistries.FIREPIT.get()) || firepit.getValue(FirepitBlock.LIT)) continue;
                FirepitStructure.Size size = FirepitStructure.bestCandidate(level, origin, recipes);
                for (FirepitStructure.Slot slot : FirepitStructure.slots(origin, size)) {
                    BlockState state = level.getBlockState(slot.pos());
                    if (slot.requirement() == FirepitStructure.Requirement.CHAMBER) {
                        if (state.isAir()) {
                            if (chamberSample != null)
                                nextGhosts.add(new Ghost(slot.pos(), chamberSample, heldFires, true));
                            continue;
                        }
                    }
                    if (FirepitStructure.satisfies(state, slot.requirement(), recipes)) continue;
                    if (slot.requirement() != FirepitStructure.Requirement.CHAMBER
                            && (state.isAir() || state.canBeReplaced())) {
                        TagKey<Block> tag = slot.requirement() == FirepitStructure.Requirement.HULL
                                ? FirepitRegistries.FIREPIT_HULL
                                : FirepitRegistries.FIREPIT_FLOOR;
                        boolean matches =
                                held != null && held.defaultBlockState().is(tag);
                        BlockState ghost = matches ? held.defaultBlockState() : firstOf(tag);
                        if (ghost != null) nextGhosts.add(new Ghost(slot.pos(), ghost, matches, false));
                    } else {
                        nextInvalid.add(slot.pos());
                    }
                }
            }
        }
        ghosts = List.copyOf(nextGhosts);
        invalid = List.copyOf(nextInvalid);
    }

    private static Block heldBlock(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof BlockItem blockItem) return blockItem.getBlock();
        }
        return null;
    }

    private static boolean holdsPreviewTool(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).is(FirepitRegistries.FIREPIT_PREVIEW_TOOLS)) return true;
        }
        return false;
    }

    private static BlockState firstInput(List<RecipeHolder<FirepitRecipe>> recipes) {
        for (RecipeHolder<FirepitRecipe> recipe : recipes) {
            for (ItemStack stack : recipe.value().ingredient().getItems()) {
                if (stack.getItem() instanceof BlockItem blockItem)
                    return blockItem.getBlock().defaultBlockState();
            }
        }
        return null;
    }

    private static BlockState firstOf(TagKey<Block> tag) {
        for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
            return holder.value().defaultBlockState();
        }
        return null;
    }

    private static List<BlockPos> nearbyFirepits(ClientLevel level, Player player) {
        List<BlockPos> found = new ArrayList<>();
        int chunkX = player.blockPosition().getX() >> 4;
        int chunkZ = player.blockPosition().getZ() >> 4;
        double rangeSq = (double) RANGE * RANGE;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunk(chunkX + dx, chunkZ + dz, false);
                if (chunk == null) continue;
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof FirepitBlockEntity
                            && blockEntity.getBlockPos().distToCenterSqr(player.position()) <= rangeSq) {
                        found.add(blockEntity.getBlockPos());
                    }
                }
            }
        return found;
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        if (ghosts.isEmpty() && invalid.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        float time = minecraft.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float pulse = 0.5F + 0.5F * (float) Math.sin(time * Math.PI * 2.0 / PULSE_TICKS);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        BlockRenderDispatcher dispatcher = minecraft.getBlockRenderer();

        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);

        VertexConsumer translucent = new AlphaVertexConsumer(buffers.getBuffer(GHOST), 0.2F);
        for (Ghost ghost : ghosts) {
            poseStack.pushPose();
            poseStack.translate(
                    ghost.pos().getX(), ghost.pos().getY(), ghost.pos().getZ());
            poseStack.translate(0.5F, 0.5F, 0.5F);
            poseStack.scale(0.5F, 0.5F, 0.5F);
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            dispatcher
                    .getModelRenderer()
                    .renderModel(
                            poseStack.last(),
                            translucent,
                            ghost.state(),
                            dispatcher.getBlockModel(ghost.state()),
                            1.0F,
                            1.0F,
                            1.0F,
                            LightTexture.FULL_BRIGHT,
                            OverlayTexture.NO_OVERLAY,
                            ModelData.EMPTY,
                            null);
            poseStack.popPose();
        }
        buffers.endBatch(GHOST);

        VertexConsumer filled = buffers.getBuffer(RenderType.debugFilledBox());
        for (BlockPos pos : invalid) {
            AABB box = new AABB(pos).inflate(0.005);
            LevelRenderer.addChainedFilledBoxVertices(
                    poseStack,
                    filled,
                    box.minX,
                    box.minY,
                    box.minZ,
                    box.maxX,
                    box.maxY,
                    box.maxZ,
                    1.0F,
                    0.1F,
                    0.1F,
                    0.15F + 0.3F * pulse);
        }
        buffers.endBatch(RenderType.debugFilledBox());

        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (BlockPos pos : invalid) {
            LevelRenderer.renderLineBox(
                    poseStack, lines, new AABB(pos).inflate(0.005), 1.0F, 0.15F, 0.15F, 0.6F + 0.4F * pulse);
        }
        for (Ghost ghost : ghosts) {
            if (ghost.chamber()) {
                LevelRenderer.renderLineBox(
                        poseStack, lines, new AABB(ghost.pos()).deflate(0.05), 1.0F, 0.6F, 0.1F, 0.4F + 0.6F * pulse);
                continue;
            }
            if (!ghost.held()) continue;
            LevelRenderer.renderLineBox(
                    poseStack, lines, new AABB(ghost.pos()).deflate(0.05), 0.2F, 1.0F, 0.3F, 0.25F + 0.75F * pulse);
        }
        buffers.endBatch(RenderType.lines());

        poseStack.popPose();
    }

    private record AlphaVertexConsumer(VertexConsumer delegate, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alphaValue) {
            delegate.setColor(red, green, blue, Math.round(alphaValue * alpha));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            delegate.setNormal(x, y, z);
            return this;
        }
    }
}
