package com.carjem.sampackemitweaks.mixin.compat;

import java.util.Map;
import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * Works out Every Compat's creative-tab items once instead of once per tab.
 * <p>
 * Every Compat registers {@code registerItemsToTabs} through Moonlight, which runs it for every
 * BuildCreativeModeTabContentsEvent, so once for each of the pack's creative tabs. Each call walks
 * every module and every wood/stone type, checking Every Compat's entry configs for each item
 * ({@code getAllItemsOfType}), to build a map of tab to items, then adds only the entries for the
 * tab being built. Building all tabs on joining a world spent ~1.7 s of the Render thread there
 * (~two thirds of the whole build; profile, 2026-12-13).
 * <p>
 * The map depends on no event: the modules, the registered items and the entry configs (which
 * need a restart) are fixed by then. So the first call's map is kept and later calls reuse it,
 * skipping the walk; each call still adds its own tab's entries from it as before.
 * <p>
 * Off with {@code -Dsampack_emitweaks.everyCompatTabMemo=false}.
 */
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.every_compat.EveryCompat", remap = false)
public class EveryCompatTabItemsMixin {

    @Unique
    private static final boolean sampack_emitweaks$enabled =
        !"false".equalsIgnoreCase(System.getProperty("sampack_emitweaks.everyCompatTabMemo"));

    @Unique
    private static Map<?, ?> sampack_emitweaks$memo;

    @Unique
    private static Map<?, ?> sampack_emitweaks$pending;

    @ModifyVariable(method = "registerItemsToTabs", at = @At("STORE"), ordinal = 0)
    private static Map<?, ?> sampack_emitweaks$reuseMap(Map<?, ?> fresh) {
        if (!sampack_emitweaks$enabled) {
            return fresh;
        }
        synchronized (EveryCompatTabItemsMixin.class) {
            if (sampack_emitweaks$memo != null) {
                return sampack_emitweaks$memo;
            }
            sampack_emitweaks$pending = fresh;
            return fresh;
        }
    }

    @WrapOperation(
        method = "registerItemsToTabs",
        at = @At(value = "INVOKE",
            target = "Lnet/mehvahdjukaar/every_compat/EveryCompat;forAllModules(Ljava/util/function/Consumer;)V"))
    private static void sampack_emitweaks$walkOnce(Consumer<?> action, Operation<Void> original) {
        if (!sampack_emitweaks$enabled) {
            original.call(action);
            return;
        }
        synchronized (EveryCompatTabItemsMixin.class) {
            if (sampack_emitweaks$memo != null) {
                return;
            }
            original.call(action);
            sampack_emitweaks$memo = sampack_emitweaks$pending;
            sampack_emitweaks$pending = null;
        }
    }
}
