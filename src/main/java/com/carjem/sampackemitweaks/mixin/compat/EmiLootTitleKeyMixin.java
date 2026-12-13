package com.carjem.sampackemitweaks.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.resources.ResourceLocation;

/**
 * EMI Loot's loot-table stacks ({@code EmiStackWithTitle}) return {@code getId().toString()} as
 * their EMI key, a new String on every call. EMI calls getKey() for every hash and equality check
 * of its recipe index maps (~195k recipes here), and a fastutil custom-strategy map runs the
 * equality check on every slot it probes past, so these Strings were ~8% of the EMI reload
 * thread (profile, 2026-12-13). The id is final and no subclass overrides getId(), so the String
 * is made once per stack; it is equal to the one EMI Loot would have made.
 */
@Pseudo
@Mixin(targets = "fzzyhmstrs.emi_loot.util.stack.EmiStackWithTitle", remap = false)
public abstract class EmiLootTitleKeyMixin {

    @Unique
    private String sampack_emitweaks$key;

    @Shadow
    public abstract ResourceLocation getId();

    /**
     * @author CarJem
     * @reason Same String every call instead of a new one; hot in EMI's index maps.
     */
    @Overwrite
    public Object getKey() {
        String key = sampack_emitweaks$key;
        if (key == null) {
            key = getId().toString();
            sampack_emitweaks$key = key;
        }
        return key;
    }
}
