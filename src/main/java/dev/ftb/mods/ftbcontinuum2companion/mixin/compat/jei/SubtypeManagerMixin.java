package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.jei;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import mezz.jei.api.ingredients.IIngredientTypeWithSubtypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.ingredients.subtypes.UidContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "mezz.jei.library.ingredients.subtypes.SubtypeManager", remap = false)
public class SubtypeManagerMixin {
    @Unique
    private static final Logger continuum2$LOGGER = LoggerFactory.getLogger("continuum2/jei");

    @Unique
    private static final Set<String> continuum2$REPORTED = ConcurrentHashMap.newKeySet();

    @WrapMethod(
            method =
                    "getSubtypeData(Lmezz/jei/api/ingredients/IIngredientTypeWithSubtypes;Ljava/lang/Object;Lmezz/jei/api/ingredients/subtypes/UidContext;)Ljava/lang/Object;")
    private Object continuum2$guardSubtypeData(
            IIngredientTypeWithSubtypes<?, ?> type, Object ingredient, UidContext context, Operation<Object> original) {
        try {
            return original.call(type, ingredient, context);
        } catch (RuntimeException | LinkageError problem) {
            continuum2$report(problem);
            return null;
        }
    }

    @WrapMethod(
            method =
                    "getSubtypeData(Lmezz/jei/api/ingredients/IIngredientTypeWithSubtypes;Lmezz/jei/api/ingredients/ITypedIngredient;Lmezz/jei/api/ingredients/subtypes/UidContext;)Ljava/lang/Object;")
    private Object continuum2$guardTypedSubtypeData(
            IIngredientTypeWithSubtypes<?, ?> type,
            ITypedIngredient<?> ingredient,
            UidContext context,
            Operation<Object> original) {
        try {
            return original.call(type, ingredient, context);
        } catch (RuntimeException | LinkageError problem) {
            continuum2$report(problem);
            return null;
        }
    }

    @WrapMethod(
            method =
                    "getSubtypeInfo(Lmezz/jei/api/ingredients/IIngredientTypeWithSubtypes;Ljava/lang/Object;Lmezz/jei/api/ingredients/subtypes/UidContext;)Ljava/lang/String;")
    private String continuum2$guardSubtypeInfo(
            IIngredientTypeWithSubtypes<?, ?> type, Object ingredient, UidContext context, Operation<String> original) {
        try {
            return original.call(type, ingredient, context);
        } catch (RuntimeException | LinkageError problem) {
            continuum2$report(problem);
            return "";
        }
    }

    @Unique
    private static void continuum2$report(Throwable problem) {
        String source = continuum2$sourceOf(problem);
        if (continuum2$REPORTED.add(source)) {
            continuum2$LOGGER.warn(
                    "[jei] {} threw while reading an item's subtype, so JEI would have dropped every recipe and tag page holding that item. Treating it as having no subtype instead",
                    source,
                    problem);
        }
    }

    @Unique
    private static String continuum2$sourceOf(@Nullable Throwable problem) {
        if (problem == null) {
            return "an unknown subtype interpreter";
        }
        StackTraceElement[] frames = problem.getStackTrace();
        return frames.length == 0 ? problem.getClass().getName() : frames[0].getClassName();
    }
}
