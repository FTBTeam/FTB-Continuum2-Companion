package dev.ftb.mods.ftbcontinuum2companion.compat.create;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.OrientedContraptionEntity;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterBlock;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import com.simibubi.create.content.contraptions.bearing.ClockworkBearingBlockEntity;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.gantry.GantryContraption;
import com.simibubi.create.content.contraptions.gantry.GantryContraptionEntity;
import com.simibubi.create.content.contraptions.piston.LinearActuatorBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.drill.DrillMovementBehaviour;
import com.simibubi.create.content.kinetics.gantry.GantryShaftBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawMovementBehaviour;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create.ClockworkBearingHandsAccessor;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.apache.commons.lang3.tuple.MutablePair;

public final class ContraptionLoad {
    private static final int GANTRY_GRACE_TICKS = 2;
    private static final int OVERSTRESSED_HOLD_TICKS = 100;
    private static final Map<Contraption, Measured> LOADS = new WeakHashMap<>();

    private record Measured(int actors, Load load) {}

    public record Load(float impact, int tools) {
        public static final Load NONE = new Load(0F, 0);

        public Load plus(Load other) {
            if (other.tools == 0) {
                return this;
            }
            if (tools == 0) {
                return other;
            }
            return new Load(impact + other.impact, tools + other.tools);
        }
    }

    public interface Holder {
        float continuum2$carriedImpact();

        int continuum2$carriedTools();

        void continuum2$setCarried(float impact, int tools);

        Load continuum2$gantryLoad(long gameTime, boolean overStressed);

        void continuum2$reportGantry(Load load, long gameTime);

        void continuum2$releaseGantry();
    }

    private ContraptionLoad() {}

    public static Load of(@Nullable AbstractContraptionEntity entity) {
        if (entity == null || !entity.isAlive()) {
            return Load.NONE;
        }
        Contraption contraption = entity.getContraption();
        if (contraption == null) {
            return Load.NONE;
        }
        int actors = contraption.getActors().size();
        Measured measured = LOADS.get(contraption);
        if (measured == null || measured.actors() != actors) {
            measured = new Measured(actors, measure(contraption));
            LOADS.put(contraption, measured);
        }
        return measured.load();
    }

    public static boolean blockedOnRails(AbstractContraptionEntity entity, MovementBehaviour actor) {
        if (!(entity instanceof OrientedContraptionEntity)) {
            return false;
        }
        boolean tool = actor instanceof DrillMovementBehaviour
                || actor instanceof SawMovementBehaviour
                || actor instanceof HarvesterMovementBehaviour;
        return tool && CompanionConfig.blockToolsOnCartsAndTrains();
    }

    public static void refresh(KineticBlockEntity mover) {
        Holder holder = (Holder) mover;
        Load load = carriedBy(mover, holder);
        if (load == null) {
            return;
        }
        if (!CompanionConfig.contraptionToolStress()) {
            load = Load.NONE;
        }
        if (load.impact() == holder.continuum2$carriedImpact() && load.tools() == holder.continuum2$carriedTools()) {
            return;
        }
        holder.continuum2$setCarried(load.impact(), load.tools());
        if (mover.hasNetwork()) {
            mover.getOrCreateNetwork().updateStressFor(mover, mover.calculateStressApplied());
        }
        mover.sendData();
    }

    @Nullable
    public static BlockPos chargeGantryShaft(GantryContraptionEntity entity, @Nullable BlockPos previous) {
        Level level = entity.level();
        if (level.isClientSide || !entity.isAlive() || !(entity.getContraption() instanceof GantryContraption gantry)) {
            return previous;
        }
        BlockPos pos = BlockPos.containing(entity.getAnchorVec().add(0.5, 0.5, 0.5))
                .relative(gantry.getFacing().getOpposite());
        if (previous != null
                && !previous.equals(pos)
                && level.isLoaded(previous)
                && level.getBlockEntity(previous) instanceof GantryShaftBlockEntity left) {
            ((Holder) left).continuum2$releaseGantry();
            refresh(left);
        }
        if (level.getBlockEntity(pos) instanceof GantryShaftBlockEntity shaft) {
            ((Holder) shaft).continuum2$reportGantry(of(entity), level.getGameTime());
            return pos;
        }
        return null;
    }

    @Nullable
    private static Load carriedBy(KineticBlockEntity mover, Holder holder) {
        if (mover instanceof MechanicalBearingBlockEntity bearing) {
            return of(bearing.getMovedContraption());
        }
        if (mover instanceof LinearActuatorBlockEntity actuator) {
            return of(actuator.movedContraption);
        }
        if (mover instanceof ClockworkBearingBlockEntity) {
            ClockworkBearingHandsAccessor hands = (ClockworkBearingHandsAccessor) mover;
            return of(hands.continuum2$hourHand()).plus(of(hands.continuum2$minuteHand()));
        }
        if (mover instanceof GantryShaftBlockEntity) {
            Level level = mover.getLevel();
            return level == null
                    ? Load.NONE
                    : holder.continuum2$gantryLoad(level.getGameTime(), mover.isOverStressed());
        }
        return null;
    }

    public static boolean gantryLoadFresh(long seen, long gameTime, boolean overStressed) {
        long age = gameTime - seen;
        return age <= GANTRY_GRACE_TICKS || overStressed && age <= OVERSTRESSED_HOLD_TICKS;
    }

    private static Load measure(Contraption contraption) {
        float impact = 0F;
        int tools = 0;
        for (MutablePair<StructureBlockInfo, MovementContext> actor : contraption.getActors()) {
            float each = impactOf(actor.getLeft().state());
            if (each > 0F) {
                impact += each;
                tools++;
            }
        }
        return tools == 0 ? Load.NONE : new Load(impact, tools);
    }

    private static float impactOf(BlockState state) {
        if (state.getBlock() instanceof HarvesterBlock) {
            return (float) CompanionConfig.harvesterStressImpact();
        }
        return (float) BlockStressValues.getImpact(state.getBlock());
    }
}
