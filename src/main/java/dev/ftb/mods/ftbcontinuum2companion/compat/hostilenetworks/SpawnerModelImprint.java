package dev.ftb.mods.ftbcontinuum2companion.compat.hostilenetworks;

import dev.shadowsoffire.hostilenetworks.data.DataModel;
import dev.shadowsoffire.hostilenetworks.data.DataModelRegistry;
import dev.shadowsoffire.hostilenetworks.data.EntityDataModel;
import dev.shadowsoffire.hostilenetworks.data.ModelTierRegistry;
import dev.shadowsoffire.hostilenetworks.item.BlankDataModelItem;
import dev.shadowsoffire.hostilenetworks.item.DataModelItem;
import dev.shadowsoffire.hostilenetworks.item.DeepLearnerItem;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import java.util.Collection;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.ComponentItemHandler;

public final class SpawnerModelImprint {
    public static final String IMPRINTED_KEY = "continuum2.hnn.spawner_imprinted";
    public static final String EMPTY_SPAWNER_KEY = "continuum2.hnn.spawner_empty";
    public static final String NO_MODEL_KEY = "continuum2.hnn.spawner_no_model";
    public static final String EMPTY_LEARNER_KEY = "continuum2.hnn.learner_empty";

    private static final int KILLS = 10;
    private static final ResourceLocation DATA_MODEL =
            ResourceLocation.fromNamespaceAndPath("hostilenetworks", "data_model");

    private SpawnerModelImprint() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, SpawnerModelImprint::onRightClick);
    }

    private static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (!player.isShiftKeyDown()) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!level.getBlockState(pos).is(Blocks.SPAWNER)) {
            return;
        }
        ItemStack held = event.getItemStack();
        Item item = held.getItem();
        if (!(item instanceof DataModelItem || item instanceof BlankDataModelItem || item instanceof DeepLearnerItem)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            imprint(serverLevel, pos, serverPlayer, event.getHand(), held);
        }
    }

    private static void imprint(
            ServerLevel level, BlockPos pos, ServerPlayer player, InteractionHand hand, ItemStack held) {
        EntityType<?> type = spawnerEntity(level, pos);
        if (type == null) {
            player.sendSystemMessage(Component.translatable(EMPTY_SPAWNER_KEY).withStyle(ChatFormatting.RED));
            return;
        }
        EntityDataModel model = modelFor(type);
        if (model == null) {
            player.sendSystemMessage(
                    Component.translatable(NO_MODEL_KEY, type.getDescription()).withStyle(ChatFormatting.RED));
            return;
        }

        if (held.getItem() instanceof DeepLearnerItem) {
            if (!imprintLearner(held, model)) {
                player.sendSystemMessage(
                        Component.translatable(EMPTY_LEARNER_KEY).withStyle(ChatFormatting.RED));
                return;
            }
        } else if (held.getItem() instanceof BlankDataModelItem) {
            ItemStack attuned = new ItemStack(BuiltInRegistries.ITEM.get(DATA_MODEL));
            imprintModel(attuned, model);
            held.shrink(1);
            if (held.isEmpty()) {
                player.setItemInHand(hand, attuned);
            } else if (!player.getInventory().add(attuned)) {
                player.drop(attuned, false);
            }
        } else {
            imprintModel(held, model);
        }

        level.destroyBlock(pos, false, player);
        player.sendSystemMessage(
                Component.translatable(IMPRINTED_KEY, model.name(), KILLS).withStyle(ChatFormatting.GREEN));
    }

    private static boolean imprintLearner(ItemStack learner, EntityDataModel model) {
        ComponentItemHandler handler = DeepLearnerItem.getItemHandler(learner);
        int target = -1;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (holds(stack, model)) {
                target = slot;
                break;
            }
            if (target < 0) {
                target = slot;
            }
        }
        if (target < 0) {
            return false;
        }
        ItemStack stack = handler.getStackInSlot(target).copy();
        imprintModel(stack, model);
        handler.setStackInSlot(target, stack);
        return true;
    }

    private static boolean holds(ItemStack stack, EntityDataModel model) {
        DynamicHolder<DataModel> stored = DataModelItem.getStoredModel(stack);
        return stored.isBound() && stored.get() == model;
    }

    private static void imprintModel(ItemStack stack, EntityDataModel model) {
        if (!holds(stack, model)) {
            DataModelItem.setStoredModel(stack, model);
            DataModelItem.setData(stack, 0);
            DataModelItem.setIters(stack, 0);
        }
        int data = DataModelItem.getData(stack);
        for (int kill = 0; kill < KILLS; kill++) {
            data += model.getDataGained(ModelTierRegistry.getByData(model, data));
        }
        DataModelItem.setData(stack, data);
    }

    @Nullable
    private static EntityDataModel modelFor(EntityType<?> type) {
        Collection<EntityDataModel> models = DataModelRegistry.INSTANCE.getForEntity(type);
        EntityDataModel fallback = null;
        for (EntityDataModel model : models) {
            if (model.entity() == type) {
                return model;
            }
            if (fallback == null) {
                fallback = model;
            }
        }
        return fallback;
    }

    @Nullable
    private static EntityType<?> spawnerEntity(ServerLevel level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof SpawnerBlockEntity)) {
            return null;
        }
        CompoundTag tag = blockEntity.saveWithoutMetadata(level.registryAccess());
        String id = tag.getCompound("SpawnData").getCompound("entity").getString("id");
        if (id.isEmpty()) {
            return null;
        }
        return EntityType.byString(id).orElse(null);
    }
}
