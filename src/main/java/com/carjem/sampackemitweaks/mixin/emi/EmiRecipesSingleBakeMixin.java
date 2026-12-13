package com.carjem.sampackemitweaks.mixin.emi;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

import dev.emi.emi.registry.EmiRecipes;

/**
 * Builds EMI's recipe index once per reload instead of twice.
 * <p>
 * {@code EmiRecipes.bake()} builds a {@code Manager} with {@code doSort = false} on the reload
 * worker, then starts a second thread ({@code EmiRecipes$Worker}) that builds the same
 * {@code Manager} again with {@code doSort = true} and swaps it in ("Baked recipes after
 * reload"). The sorted one only differs in each category's recipe order. With this pack's
 * ~195k recipes each build takes ~11 s, and the second one ran after the player was already in
 * the world (profile, 2026-12-13).
 * <p>
 * Here the reload's own build sorts, which adds little (the sorted build took no longer than
 * the unsorted one), and the second thread is never started: {@code activeWorker} is left null,
 * as the worker itself sets it when it finishes, so EMI never shows "still baking recipes".
 * The index EMI ends up with is the one the worker would have swapped in.
 * <p>
 * Off with {@code -Dsampack_emitweaks.singleRecipeBake=false}.
 */
@Mixin(value = EmiRecipes.class, remap = false)
public class EmiRecipesSingleBakeMixin {

    @Unique
    private static final boolean sampack_emitweaks$enabled =
        !"false".equalsIgnoreCase(System.getProperty("sampack_emitweaks.singleRecipeBake"));

    @ModifyArg(
        method = "bake",
        at = @At(value = "INVOKE",
            target = "Ldev/emi/emi/registry/EmiRecipes$Manager;<init>(Ljava/util/List;Ljava/util/Map;Ljava/util/List;Z)V"),
        index = 3)
    private static boolean sampack_emitweaks$sortNow(boolean doSort) {
        return doSort || sampack_emitweaks$enabled;
    }

    /** setWorker(worker) only starts a thread for bake()'s sorted rebuild; clear() passes null. */
    @Redirect(method = "setWorker", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;start()V"))
    private static void sampack_emitweaks$skipSecondBake(Thread thread) {
        if (sampack_emitweaks$enabled) {
            EmiRecipes.activeWorker = null;
        } else {
            thread.start();
        }
    }
}
