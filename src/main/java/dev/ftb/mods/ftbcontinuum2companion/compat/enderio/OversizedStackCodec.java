package dev.ftb.mods.ftbcontinuum2companion.compat.enderio;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class OversizedStackCodec {
    private static final String COUNT_KEY = "continuum2_count";

    public static Codec<ItemStack> wrap(Codec<ItemStack> base) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<ItemStack, T>> decode(DynamicOps<T> ops, T input) {
                return base.decode(ops, input).map(pair -> {
                    ItemStack stack = pair.getFirst();
                    if (stack.isEmpty()) return pair;
                    int count = ops.get(input, COUNT_KEY)
                            .flatMap(ops::getNumberValue)
                            .map(Number::intValue)
                            .result()
                            .orElse(0);
                    if (count > stack.getCount()) stack.setCount(count);
                    return pair;
                });
            }

            @Override
            public <T> DataResult<T> encode(ItemStack stack, DynamicOps<T> ops, T prefix) {
                int count = stack.getCount();
                if (stack.isEmpty() || count <= Item.ABSOLUTE_MAX_STACK_SIZE) {
                    return base.encode(stack, ops, prefix);
                }
                return base.encode(stack.copyWithCount(Item.ABSOLUTE_MAX_STACK_SIZE), ops, prefix)
                        .flatMap(encoded -> ops.mergeToMap(encoded, ops.createString(COUNT_KEY), ops.createInt(count)));
            }

            @Override
            public String toString() {
                return "OversizedStack[" + base + "]";
            }
        };
    }

    private OversizedStackCodec() {}
}
