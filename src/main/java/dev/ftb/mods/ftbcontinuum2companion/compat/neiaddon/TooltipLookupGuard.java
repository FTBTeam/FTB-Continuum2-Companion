package dev.ftb.mods.ftbcontinuum2companion.compat.neiaddon;

import java.util.Optional;
import java.util.function.Supplier;

public final class TooltipLookupGuard {
    private static boolean lookingUp;

    private TooltipLookupGuard() {}

    public static <T> Optional<T> lookup(Supplier<Optional<T>> original) {
        if (lookingUp) {
            return Optional.empty();
        }
        lookingUp = true;
        try {
            return original.get();
        } finally {
            lookingUp = false;
        }
    }
}
