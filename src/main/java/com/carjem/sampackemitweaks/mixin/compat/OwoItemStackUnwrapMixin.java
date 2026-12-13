package com.carjem.sampackemitweaks.mixin.compat;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;

import com.carjem.sampackemitweaks.SampackEmiTweaks;
import com.carjem.sampackemitweaks.compat.OwoDerivation;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Takes owo-lib's derived-component wrapper back off stacks whose item can never derive anything.
 * <p>
 * owo gives every ItemStack a DerivedComponentMap: it swaps the stack's component prototype for a
 * wrapper holding a second PatchedDataComponentMap over the same item defaults, so items that
 * override {@code deriveStackComponents} can add computed components. Nearly no item does, yet every
 * stack pays for the wrapper and its map: ~3M of each in this pack's recipe ingredient lists alone,
 * ~300 MB (heap dump, 2026-12-11).
 * <p>
 * At the end of the constructor, after owo has set the wrapper up, this puts the item's own defaults
 * back as the prototype and clears owo's field, but only when the item keeps owo's no-op
 * {@code deriveStackComponents} and the wrapper holds no derived components (the derive it ran is
 * skipped for such items by {@link OwoDerivedComponentMapMixin}, so the wrapper reads exactly like
 * the defaults it wraps). owo checks its field for null before every later derive, and its
 * component-map copy only rewraps a prototype that is a wrapper, so such a stack behaves as if owo
 * had never wrapped it. Stacks of items that do derive keep the wrapper.
 * <p>
 * owo's field is reached through a lookup made from inside ItemStack, so this compiles without owo
 * and does nothing when it is absent.
 */
@Mixin(ItemStack.class)
public abstract class OwoItemStackUnwrapMixin {

    @Unique
    private static final Object sampack_emitweaks$NO_FIELD = new Object();

    @Unique
    private static volatile Object sampack_emitweaks$owoField;

    @Shadow
    @Final
    PatchedDataComponentMap components;

    @Shadow
    public abstract Item getItem();

    @Inject(
        method = "<init>(Lnet/minecraft/world/level/ItemLike;ILnet/minecraft/core/component/PatchedDataComponentMap;)V",
        at = @At("RETURN")
    )
    private void sampack_emitweaks$unwrapOwo(ItemLike item, int count, PatchedDataComponentMap given, CallbackInfo ci) {
        PatchedDataComponentMap map = this.components;
        if (map == null) {
            return;
        }
        PatchedDataComponentMapAccessor patched = (PatchedDataComponentMapAccessor) (Object) map;
        if (!(patched.sampack_emitweaks$prototype() instanceof OwoDerivedComponentMapAccessor derived)) {
            return;
        }
        if (!derived.sampack_emitweaks$delegate().isPatchEmpty() || OwoDerivation.derives(getItem())) {
            return;
        }
        VarHandle field = sampack_emitweaks$owoField();
        if (field == null) {
            return;
        }
        patched.sampack_emitweaks$setPrototype(derived.sampack_emitweaks$base());
        field.set((ItemStack) (Object) this, null);
    }

    @Unique
    private static VarHandle sampack_emitweaks$owoField() {
        Object cached = sampack_emitweaks$owoField;
        if (cached == null) {
            try {
                Field field = ItemStack.class.getDeclaredField("owo$derivedMap");
                // This code is merged into ItemStack, so the lookup has private access to it.
                cached = MethodHandles.lookup().unreflectVarHandle(field);
            } catch (ReflectiveOperationException | RuntimeException e) {
                SampackEmiTweaks.LOGGER.warn("[Sampack EMI Tweaks] owo-lib's ItemStack field not found; leaving its derived maps alone", e);
                cached = sampack_emitweaks$NO_FIELD;
            }
            sampack_emitweaks$owoField = cached;
        }
        return cached instanceof VarHandle handle ? handle : null;
    }
}
