package com.carjem.sampackemitweaks.mixin.compat;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.PatchedDataComponentMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads owo-lib's DerivedComponentMap without compiling against owo. */
@Mixin(targets = "io.wispforest.owo.ext.DerivedComponentMap", remap = false)
public interface OwoDerivedComponentMapAccessor {
    @Accessor("base")
    DataComponentMap sampack_emitweaks$base();

    @Accessor("delegate")
    PatchedDataComponentMap sampack_emitweaks$delegate();
}
