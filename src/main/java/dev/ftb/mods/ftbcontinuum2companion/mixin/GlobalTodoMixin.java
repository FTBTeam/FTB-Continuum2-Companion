package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.LostCitiesLocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Mixin(targets = "mcjty.lostcities.worldgen.GlobalTodo", remap = false)
public abstract class GlobalTodoMixin {
    @WrapMethod(method = "addTodo", remap = false)
    private void continuum2$serializeAddTodo(BlockPos pos, Consumer<ServerLevel> code, Operation<Void> original) {
        if (!CompanionConfig.serializeLostCitiesGeneration()) {
            original.call(pos, code);
            return;
        }
        LostCitiesLocks.GENERATION.lock();
        try {
            original.call(pos, code);
        } finally {
            LostCitiesLocks.GENERATION.unlock();
        }
    }

    @WrapMethod(method = "executeAndClearTodo", remap = false)
    private void continuum2$executeTodoOutsideLock(ServerLevel level, Operation<Void> original) {
        if (!CompanionConfig.serializeLostCitiesGeneration()) {
            original.call(level);
            return;
        }
        List<Runnable> drained = new ArrayList<>();
        LostCitiesLocks.TODO_DRAIN.set(drained);
        LostCitiesLocks.GENERATION.lock();
        try {
            original.call(level);
        } finally {
            LostCitiesLocks.GENERATION.unlock();
            LostCitiesLocks.TODO_DRAIN.remove();
        }
        for (Runnable todo : drained) {
            todo.run();
        }
    }
}
