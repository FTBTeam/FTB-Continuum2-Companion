package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.ftb.mods.ftbcontinuum2companion.worldgen.LostCitiesLocks;

import net.minecraft.core.BlockPos;

import org.spongepowered.asm.mixin.Mixin;

import java.util.List;
import java.util.function.BiConsumer;

@Mixin(targets = "mcjty.lostcities.varia.TodoQueue", remap = false)
public abstract class TodoQueueMixin {
    @WrapMethod(method = "forEach(ILjava/util/function/BiConsumer;)I", remap = false)
    private int continuum2$collectInsteadOfExecute(int n, BiConsumer<BlockPos, Object> consumer, Operation<Integer> original) {
        List<Runnable> sink = LostCitiesLocks.TODO_DRAIN.get();
        if (sink == null) {
            return original.call(n, consumer);
        }
        BiConsumer<BlockPos, Object> collector = (pos, data) -> sink.add(() -> consumer.accept(pos, data));
        return original.call(n, collector);
    }
}
