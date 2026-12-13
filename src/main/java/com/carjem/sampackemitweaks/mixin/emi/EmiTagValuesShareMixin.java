package com.carjem.sampackemitweaks.mixin.emi;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.registry.EmiTags;
import dev.emi.emi.runtime.EmiTagKey;

/**
 * {@code EmiTags.getValues(EmiTagKey)} maps the tag's members to brand-new {@code EmiStack}s on
 * every call, and every {@code TagEmiIngredient} (and every {@code copy()} of one) calls it. In
 * this pack that is ~34k tag ingredients holding ~7.5M stack objects, ~360 MB of the heap
 * (heap dump, 2026-12-11), almost all of them identical lists for the same few hundred tags.
 * <p>
 * This hands out one list per tag instead, built on first use and dropped when EMI reloads its
 * tags. The list is already unmodifiable ({@code Stream#toList}); the stacks in it are shared.
 * EMI copies a stack before changing its amount, and the remainders recipes set on tag stacks
 * come from the item itself for every recipe that keeps vanilla's {@code getRemainingItems} (see
 * {@link EmiRecipeRemainderMixin}), so sharing changes nothing a player sees except for recipes
 * with their own remainder logic on a tag input, where the last recipe built wins.
 * <p>
 * Off with {@code -Dsampack_emitweaks.shareTagStacks=false}.
 */
@Mixin(value = EmiTags.class, remap = false)
public class EmiTagValuesShareMixin {

    @Unique
    private static final boolean sampack_emitweaks$enabled =
        !"false".equalsIgnoreCase(System.getProperty("sampack_emitweaks.shareTagStacks"));

    @Unique
    private static final Map<EmiTagKey<?>, List<EmiStack>> sampack_emitweaks$shared = new ConcurrentHashMap<>();

    @WrapMethod(method = "getValues")
    private static List<EmiStack> sampack_emitweaks$sharedValues(EmiTagKey<?> key, Operation<List<EmiStack>> original) {
        if (!sampack_emitweaks$enabled || key == null) {
            return original.call(key);
        }
        List<EmiStack> values = sampack_emitweaks$shared.get(key);
        if (values == null) {
            values = original.call(key);
            if (values.isEmpty()) {
                return values;
            }
            List<EmiStack> raced = sampack_emitweaks$shared.putIfAbsent(key, values);
            if (raced != null) {
                values = raced;
            }
        }
        return values;
    }

    // Cleared on both ends: a lookup made while reload is refilling EMI's tag table must not
    // outlive it.
    @Inject(method = "reload", at = {@At("HEAD"), @At("RETURN")})
    private static void sampack_emitweaks$dropShared(CallbackInfo ci) {
        sampack_emitweaks$shared.clear();
    }
}
