package dev.ftb.mods.ftbcontinuum2companion.variant;

import com.mojang.brigadier.CommandDispatcher;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.client.variant.VariantClientHooks;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class VariantCalls {
    private static final String CALL_ERA = "future";
    private static final boolean TEMPAD = ModList.get().isLoaded("tempad");

    private static final Map<UUID, MultidimensionalVariant> LIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_CALL = new ConcurrentHashMap<>();

    private VariantCalls() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(VariantCalls::registerPayloads);
        NeoForge.EVENT_BUS.addListener(VariantCalls::registerCommands);
        NeoForge.EVENT_BUS.addListener(VariantCalls::addReloadListeners);
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> VariantShops.syncAll());
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> {
            LIVE.clear();
            LAST_CALL.clear();
        });
        NeoForge.EVENT_BUS.addListener(VariantCalls::onDatapackSync);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .optional()
                .playToClient(
                        VariantPickerPayload.TYPE,
                        VariantPickerPayload.STREAM_CODEC,
                        (payload, context) -> context.enqueueWork(() -> VariantClientHooks.openPicker(payload)));
    }

    private static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new VariantDefinitions(event.getRegistryAccess()));
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            VariantShops.syncAll();
        }
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("multidimcall")
                .executes(context -> openPicker(context.getSource().getPlayerOrException()))
                .then(Commands.argument("variant", ResourceLocationArgument.id())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                VariantDefinitions.all().keySet(), builder))
                        .executes(context -> call(
                                context.getSource().getPlayerOrException(),
                                ResourceLocationArgument.getId(context, "variant")))));
    }

    private static int openPicker(ServerPlayer player) {
        Optional<Component> refusal = refusal(player);
        if (refusal.isPresent()) {
            player.sendSystemMessage(refusal.get());
            return 0;
        }
        List<VariantPickerPayload.Entry> entries = new ArrayList<>();
        for (Map.Entry<ResourceLocation, VariantDefinition> entry :
                VariantDefinitions.all().entrySet()) {
            VariantDefinition definition = entry.getValue();
            if (unlocked(player, definition)) {
                entries.add(new VariantPickerPayload.Entry(
                        entry.getKey(), definition.name(), definition.icon(), definition.chrononCost()));
            }
        }
        PacketDistributor.sendToPlayer(player, new VariantPickerPayload(chronons(player), entries));
        return 1;
    }

    private static int call(ServerPlayer player, ResourceLocation id) {
        Optional<Component> refusal = refusal(player);
        if (refusal.isPresent()) {
            player.sendSystemMessage(refusal.get());
            return 0;
        }
        Optional<VariantDefinition> found =
                VariantDefinitions.get(id).filter(definition -> unlocked(player, definition));
        if (found.isEmpty()) {
            player.sendSystemMessage(Component.translatable("continuum2.variant.unknown", id.toString()));
            return 0;
        }
        VariantDefinition definition = found.get();
        MultidimensionalVariant variant =
                Variants.MULTIDIMENSIONAL_VARIANT.get().create(player.serverLevel());
        if (variant == null) {
            player.sendSystemMessage(Component.translatable("continuum2.variant.failed"));
            return 0;
        }
        if (!drawChronons(player, definition.chrononCost())) {
            player.sendSystemMessage(
                    Component.translatable("continuum2.variant.no_chronons", definition.chrononCost()));
            return 0;
        }
        if (!summon(player, definition, variant)) {
            if (TEMPAD) {
                TempadChronons.refund(player, definition.chrononCost());
            }
            player.sendSystemMessage(Component.translatable("continuum2.variant.failed"));
            return 0;
        }
        return 1;
    }

    private static Optional<Component> refusal(ServerPlayer player) {
        if (!CompanionConfig.variantsEnabled()) {
            return Optional.of(Component.translatable("continuum2.variant.disabled"));
        }
        boolean inFuture = TimeVaultEras.eraFor(player.level())
                .map(Era::id)
                .filter(CALL_ERA::equals)
                .isPresent();
        if (!inFuture) {
            return Optional.of(Component.translatable("continuum2.variant.future_only"));
        }
        MultidimensionalVariant live = LIVE.get(player.getUUID());
        if (live != null) {
            if (live.isAlive() && !live.isRemoved()) {
                return Optional.of(Component.translatable("continuum2.variant.already_here"));
            }
            LIVE.remove(player.getUUID());
        }
        Long last = LAST_CALL.get(player.getUUID());
        int cooldown = CompanionConfig.variantCallCooldownTicks();
        if (last != null && cooldown > 0) {
            long waited = player.level().getGameTime() - last;
            if (waited < cooldown) {
                return Optional.of(
                        Component.translatable("continuum2.variant.cooldown", Mth.ceil((cooldown - waited) / 20.0F)));
            }
        }
        return Optional.empty();
    }

    private static boolean unlocked(ServerPlayer player, VariantDefinition definition) {
        return definition.stage().map(player.getTags()::contains).orElse(true);
    }

    private static int chronons(ServerPlayer player) {
        return TEMPAD ? TempadChronons.available(player) : Integer.MAX_VALUE;
    }

    private static boolean drawChronons(ServerPlayer player, int cost) {
        return !TEMPAD || TempadChronons.draw(player, cost);
    }

    private static boolean summon(ServerPlayer player, VariantDefinition definition, MultidimensionalVariant variant) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0);
        Vec3 ahead = look.lengthSqr() < 1.0E-4 ? Vec3.ZERO : look.normalize().scale(2.5);
        Vec3 pos = player.position().add(ahead);
        float yaw = player.getYRot() + 180.0F;
        variant.moveTo(pos.x, player.getY(), pos.z, yaw, 0.0F);
        variant.setYHeadRot(yaw);
        variant.setYBodyRot(yaw);
        variant.setup(player, definition.shop(), CompanionConfig.variantLifetimeTicks());
        if (!level.addFreshEntity(variant)) {
            return false;
        }
        level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + 1.0, pos.z, 80, 0.3, 0.9, 0.3, 0.6);
        level.playSound(null, variant.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.8F, 1.6F);
        LIVE.put(player.getUUID(), variant);
        LAST_CALL.put(player.getUUID(), level.getGameTime());
        return true;
    }
}
