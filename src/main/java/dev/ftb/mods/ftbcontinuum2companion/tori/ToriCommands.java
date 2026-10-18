package dev.ftb.mods.ftbcontinuum2companion.tori;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public final class ToriCommands {
    private ToriCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("tori")
                .then(Commands.literal("strike")
                        .then(Commands.argument("meteor", ResourceLocationArgument.id())
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(ctx -> strike(
                                                ctx.getSource(),
                                                ResourceLocationArgument.getId(ctx, "meteor"),
                                                BlockPosArgument.getBlockPos(ctx, "pos"))))));
    }

    private static int strike(CommandSourceStack source, ResourceLocation id, BlockPos pos) {
        return Tori.meteor(source.getServer().getRecipeManager(), id)
                .map(holder -> {
                    Entity entity = source.getEntity();
                    UUID operator = entity == null ? Util.NIL_UUID : entity.getUUID();
                    MeteorStrikes.get(source.getServer())
                            .launch(
                                    id,
                                    new MeteorTarget(source.getLevel().dimension(), pos),
                                    operator,
                                    holder.value().radius());
                    source.sendSuccess(
                            () -> Component.translatable(
                                    "continuum2.tori.command.launched", id.toString(), pos.toShortString()),
                            true);
                    return 1;
                })
                .orElseGet(() -> {
                    source.sendFailure(Component.translatable("continuum2.tori.command.unknown", id.toString()));
                    return 0;
                });
    }
}
