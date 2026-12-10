package dev.ftb.mods.ftbcontinuum2companion.compat.mbtool;

import aztech.modern_industrialization.machines.MachineBlock;
import aztech.modern_industrialization.machines.models.MachineModelClientData;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

public final class MbtoolPreviewFacing {
    private static final Direction STORED_FRONT = Direction.SOUTH;

    private static int rotation;

    private MbtoolPreviewFacing() {}

    public static void setRotation(int quarterTurns) {
        rotation = ((quarterTurns % 4) + 4) % 4;
    }

    public static ModelData modelData(
            BakedModel model, BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData original) {
        ModelData data = model.getModelData(level, pos, state, original);
        if (!(state.getBlock() instanceof MachineBlock)) {
            return data;
        }
        Direction front = STORED_FRONT;
        for (int i = 0; i < rotation; i++) {
            front = front.getClockWise();
        }
        return data.derive()
                .with(MachineModelClientData.KEY, new MachineModelClientData(null, front))
                .build();
    }
}
