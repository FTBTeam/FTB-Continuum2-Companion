package dev.ftb.mods.ftbcontinuum2companion.compat.createtiers;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BeltShaftSources {
    private static final Logger LOGGER = LoggerFactory.getLogger(BeltShaftSources.class);
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    public record Source(@Nullable Object tier, @Nullable ResourceLocation blockId, ItemStack refund) {}

    private record Reflection(
            Class<?> attached,
            Method getAttachedTier,
            Method clearAttachedTier,
            Class<?> provenance,
            Method getSourceId,
            Method clearSourceId,
            Method restore,
            Method sourceStack) {}

    private static volatile boolean resolved;
    private static volatile Reflection reflection;

    private BeltShaftSources() {}

    @Nullable
    public static Source capture(Level level, BlockPos pos) {
        Reflection r = resolve();
        if (r == null || level.isClientSide) {
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            return null;
        }
        try {
            Object tier =
                    r.attached().isInstance(blockEntity) ? r.getAttachedTier().invoke(blockEntity) : null;
            ResourceLocation id = r.provenance().isInstance(blockEntity)
                    ? (ResourceLocation) r.getSourceId().invoke(blockEntity)
                    : null;
            ItemStack refund = (ItemStack) r.sourceStack().invoke(null, blockEntity);
            return new Source(tier, id, refund == null ? ItemStack.EMPTY : refund.copy());
        } catch (Exception e) {
            report(e);
            return null;
        }
    }

    public static void clear(Level level, BlockPos pos) {
        Reflection r = resolve();
        if (r == null || level.isClientSide) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            return;
        }
        try {
            if (r.attached().isInstance(blockEntity)) {
                r.clearAttachedTier().invoke(blockEntity);
            }
            if (r.provenance().isInstance(blockEntity)) {
                r.clearSourceId().invoke(blockEntity);
            }
        } catch (Exception e) {
            report(e);
        }
    }

    public static void restore(Level level, BlockPos pos, Source source) {
        Reflection r = resolve();
        if (r == null || level.isClientSide) {
            return;
        }
        try {
            r.restore().invoke(null, level, pos, source.tier(), source.blockId());
        } catch (Exception e) {
            report(e);
        }
    }

    @Nullable
    private static Reflection resolve() {
        if (resolved) {
            return reflection;
        }
        synchronized (BeltShaftSources.class) {
            if (!resolved) {
                try {
                    Class<?> attached = Class.forName("com.createtiers.api.IAttachedTierBlockEntity");
                    Class<?> provenance = Class.forName("com.createtiers.api.IReplacementSourceBlockEntity");
                    Class<?> tier = Class.forName("com.createtiers.api.Tier");
                    Class<?> transfer = Class.forName("com.createtiers.foundation.utility.AttachedTierTransfer");
                    Class<?> policy = Class.forName("com.createtiers.foundation.utility.BeltPulleySourcePolicy");
                    reflection = new Reflection(
                            attached,
                            attached.getMethod("getAttachedTier"),
                            attached.getMethod("clearAttachedTier"),
                            provenance,
                            provenance.getMethod("getCreateTiersReplacementSourceBlockId"),
                            provenance.getMethod("clearCreateTiersReplacementSourceBlockId"),
                            transfer.getMethod("restore", Level.class, BlockPos.class, tier, ResourceLocation.class),
                            policy.getMethod("sourceStack", BlockEntity.class));
                } catch (ClassNotFoundException e) {
                    reflection = null;
                } catch (Exception e) {
                    report(e);
                    reflection = null;
                }
                resolved = true;
            }
        }
        return reflection;
    }

    private static void report(Exception e) {
        if (REPORTED.compareAndSet(false, true)) {
            LOGGER.error("Create Tiers belt shaft source transfer failed", e);
        }
    }
}
