package com.carjem.sampackemitweaks.compat;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;

/**
 * Whether an item class takes part in owo-lib's component derivation. owo adds
 * {@code deriveStackComponents(DataComponentMap, DataComponentPatch.Builder)} to every Item as a
 * no-op (declared by {@code io.wispforest.owo.ext.OwoItem}); only an item that overrides it can
 * ever derive anything. Answered once per class.
 */
public final class OwoDerivation {
    private static final ClassValue<Boolean> DERIVES = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> itemClass) {
            try {
                return !itemClass
                        .getMethod("deriveStackComponents", DataComponentMap.class, DataComponentPatch.Builder.class)
                        .getDeclaringClass()
                        .getName()
                        .equals("io.wispforest.owo.ext.OwoItem");
            } catch (NoSuchMethodException e) {
                return true;
            }
        }
    };

    private OwoDerivation() {
    }

    public static boolean derives(Item item) {
        return DERIVES.get(item.getClass());
    }
}
