package com.carjem.sampackemitweaks.mixin.compat;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.PatchedDataComponentMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PatchedDataComponentMap.class)
public interface PatchedDataComponentMapAccessor {
    @Accessor("prototype")
    DataComponentMap sampack_emitweaks$prototype();

    @Mutable
    @Accessor("prototype")
    void sampack_emitweaks$setPrototype(DataComponentMap prototype);
}
