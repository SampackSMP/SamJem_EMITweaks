package com.carjem.sampackemitweaks.mixin.compat;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.Map;

import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops ItemStacks holding on to a HashMap from Quark that is never used.
 *
 * Quark 4.1's ItemStackMixin adds a capturedAttributes field initialised to a new HashMap, so each
 * ItemStack ever made keeps one: 6.1 million of them, ~300 MB, in this pack's heap. Quark only
 * reads or writes the map through quark$getCapturedAttributes and quark$capturePotionAttributes,
 * which nothing in Quark or any other mod in the pack calls, and its getTooltipLines hook gives
 * the stack a fresh map whenever a tooltip is drawn. Each new stack drops its map as its
 * constructor returns, so the map is short-lived young garbage instead of living as long as the stack.
 *
 * Wrapping Quark's field store itself does not work: Mixin runs this injector before Quark's field
 * initialiser is merged into the constructor, whatever the priorities. Every ItemStack but EMPTY
 * is made through the constructor hooked here (the others delegate to it).
 *
 * Without Quark there is no field and this does nothing.
 * {@code -Dsampack_emitweaks.quarkStackMaps=true} keeps Quark's map.
 */
@Mixin(ItemStack.class)
public abstract class QuarkCapturedAttributesMixin {

    @Unique
    private static final boolean sampack_emitweaks$keepQuarkMap = Boolean.getBoolean("sampack_emitweaks.quarkStackMaps");

    @Unique
    private static final Object sampack_emitweaks$NO_QUARK_FIELD = new Object();

    @Unique
    private static volatile Object sampack_emitweaks$quarkField;

    @Inject(
        method = "<init>(Lnet/minecraft/world/level/ItemLike;ILnet/minecraft/core/component/PatchedDataComponentMap;)V",
        at = @At("RETURN")
    )
    private void sampack_emitweaks$dropQuarkMap(ItemLike item, int count, PatchedDataComponentMap given, CallbackInfo ci) {
        if (sampack_emitweaks$keepQuarkMap) {
            return;
        }
        VarHandle field = sampack_emitweaks$quarkField();
        if (field != null) {
            field.set((ItemStack) (Object) this, (Map<?, ?>) null);
        }
    }

    @Unique
    private static VarHandle sampack_emitweaks$quarkField() {
        Object cached = sampack_emitweaks$quarkField;
        if (cached == null) {
            cached = sampack_emitweaks$NO_QUARK_FIELD;
            try {
                Field field = ItemStack.class.getDeclaredField("capturedAttributes");
                if (field.getType() == Map.class) {
                    // This code is merged into ItemStack, so the lookup has private access to it.
                    cached = MethodHandles.lookup().unreflectVarHandle(field);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // no Quark: nothing to drop
            }
            sampack_emitweaks$quarkField = cached;
        }
        return cached instanceof VarHandle handle ? handle : null;
    }
}
